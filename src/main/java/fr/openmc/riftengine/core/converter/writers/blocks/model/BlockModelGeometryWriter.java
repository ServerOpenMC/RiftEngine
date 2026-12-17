package fr.openmc.riftengine.core.converter.writers.blocks.model;

import com.google.gson.JsonObject;
import fr.openmc.core.utils.JsonUtils;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.block.BlockFaces;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.block.BlocksBehaviour;
import fr.openmc.riftengine.api.utils.IdentifierUtils;
import fr.openmc.riftengine.core.converter.writers.PackWriter;
import fr.openmc.riftengine.core.converter.writers.items.specials.model.converter.ModelTextureAtlas;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.resolvers.items.ResolvedItemResource;
import fr.openmc.riftengine.core.utils.BlockGeometryUtils;
import fr.openmc.riftengine.core.utils.ImageUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BlockModelGeometryWriter extends PackWriter {
    private static final String TEMPLATE_BLOCK_GEOMETRY = """
            {
                "format_version": "1.21.0",
                "minecraft:geometry": [
                    {
                        "description": {
                            "identifier": "<geometry>",
                            "texture_width": <texture_width>,
                            "texture_height": <texture_height>,
                            "visible_bounds_width": 2,
                            "visible_bounds_height": 2,
                            "visible_bounds_offset": [0, 1, 0]
                        },
                        "bones": [
                            {
                                "name": "bone",
                                "binding": "q.item_slot_to_bone_name(c.item_slot)",
                                "pivot": [0, 8, 0]
                            },
                            {
                                "name": "bone_x",
                                "parent": "bone",
                                "pivot": [0, 8, 0]
                            },
                            {
                                "name": "bone_y",
                                "parent": "bone_x",
                                "pivot": [0, 8, 0]
                            },
                            {
                                "name": "bone_z",
                                "parent": "bone_y",
                                "pivot": [0, 8, 0],
                                "cubes": [
                                    {
                                        "origin": [-8, 0, -8],
                                        "size": [16, 16, 16],
                                        "uv": {
                                            "north": {"uv": [<north_x>, <north_y>], "uv_size": [<north_width>, <north_height>]},
                                            "south": {"uv": [<south_x>, <south_y>], "uv_size": [<south_width>, <south_height>]},
                                            "east": {"uv": [<east_x>, <east_y>], "uv_size": [<east_width>, <east_height>]},
                                            "west": {"uv": [<west_x>, <west_y>], "uv_size": [<west_width>, <west_height>]},
                                            "up": {"uv": [<up_x>, <up_y>], "uv_size": [<up_width>, <up_height>]},
                                            "down": {"uv": [<down_x>, <down_y>], "uv_size": [<down_width>, <down_height>]}
                                        }
                                    }
                                ]
                            }
                        ]
                    }
                ]
            }
            """;

    private static final String TEMPLATE_CROSS_GEOMETRY = """
            {
                "format_version": "1.21.0",
                "minecraft:geometry": [
                    {
                        "description": {
                            "identifier": "<geometry>",
                            "texture_width": <texture_width>,
                            "texture_height": <texture_height>,
                            "visible_bounds_width": 2,
                            "visible_bounds_height": 2,
                            "visible_bounds_offset": [0, 1, 0]
                        },
                        "bones": [
                            { "name": "bone", "binding": "q.item_slot_to_bone_name(c.item_slot)", "pivot": [0, 8, 0] },
                            { "name": "bone_x", "parent": "bone", "pivot": [0, 8, 0] },
                            { "name": "bone_y", "parent": "bone_x", "pivot": [0, 8, 0] },
                            {
                                "name": "bone_z",
                                "parent": "bone_y",
                                "pivot": [0, 8, 0],
                                "cubes": [
                                    {
                                        "origin": [-10.2, 0, 0],
                                        "size": [20.4, 16, 0],
                                        "pivot": [0, 8, 0],
                                        "rotation": [0, 45, 0],
                                        "uv": {
                                            "north": {"uv": [0, 0], "uv_size": [<texture_width>, <texture_height>]},
                                            "south": {"uv": [0, 0], "uv_size": [<texture_width>, <texture_height>]}
                                        }
                                    },
                                    {
                                        "origin": [-10.2, 0, 0],
                                        "size": [20.4, 16, 0],
                                        "pivot": [0, 8, 0],
                                        "rotation": [0, -45, 0],
                                        "uv": {
                                            "north": {"uv": [0, 0], "uv_size": [<texture_width>, <texture_height>]},
                                            "south": {"uv": [0, 0], "uv_size": [<texture_width>, <texture_height>]}
                                        }
                                    }
                                ]
                            }
                        ]
                    }
                ]
            }
            """;

    private final List<ItemEntry> items;
    private final ItemResourceResolver resolver;

    public BlockModelGeometryWriter(List<ItemEntry> items, ItemResourceResolver resolver) {
        this.items = items;
        this.resolver = resolver;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        Set<String> modelCreated = new HashSet<>();

        for (ItemEntry item : items) {
            if (!(item.getBehaviour() instanceof BlocksBehaviour)) continue;

            String modelId = item.namespacedId();
            if (modelId == null || !modelCreated.add(modelId)) continue;

            if (BlockGeometryUtils.isCross(item)) {
                writeCrossGeometry(bedrockRootPath, javaRootPath, item);
            } else {
                writeBlockGeometry(bedrockRootPath, javaRootPath, item);
            }
        }
    }

    private void writeBlockGeometry(
            Path bedrockRootPath,
            Path javaRootPath,
            ItemEntry item
    ) throws IOException {
        BlockFaces blockFaces = BlockFaces.from(item.getBestResourcesId());
        if (blockFaces == null) return;

        Map<String, String> faceTextures = blockFaces.getFaces();
        if (faceTextures.isEmpty()) return;

        String geometryId = "geometry." + item.getNamespace() + "."
                + item.getKey().replace('/', '.');

        JsonObject modelJson = new JsonObject();
        JsonObject texturesJson = new JsonObject();

        for (Map.Entry<String, String> face : faceTextures.entrySet()) {
            String texture = face.getValue();

            if (texture != null) {
                texturesJson.addProperty(
                        face.getKey(),
                        IdentifierUtils.normalizeId(texture, item.getNamespace())
                );
            }
        }

        modelJson.add("textures", texturesJson);

        ModelTextureAtlas atlas = ModelTextureAtlas.build(
                javaRootPath,
                modelJson,
                item.getNamespace()
        );

        if (atlas == null) return;

        JsonObject geometry = createBlockGeometry(
                geometryId,
                atlas,
                faceTextures
        );

        writeJsonFile(geometryPath(bedrockRootPath, item),
                createBlockGeometry(geometryId, atlas, faceTextures));

        Path texturePath = atlasTexturePath(bedrockRootPath, item);

        Files.createDirectories(texturePath.getParent());
        ImageUtils.writePng(atlas.getImage(), texturePath);
    }

    private void writeCrossGeometry(Path bedrockRootPath, Path javaRootPath, ItemEntry item) throws IOException {
        ResolvedItemResource resource = resolver.resolve(javaRootPath, item).stream().findFirst().orElse(null);
        if (resource == null) {
            System.out.println("[CROSS] " + item.getKey() + " : aucune resource");
            return;
        }

        Path sourceTexture = bedrockRootPath.resolve("textures/rf_icon/" + resolver.resolveBedrockIdentifier(item) + "_icon.png");
        if (!Files.exists(sourceTexture)) {
            System.out.println("[CROSS] " + item.getKey() + " : texture introuvable -> " + "textures/rf_icon/" + resolver.resolveBedrockIdentifier(item) + "_icon.png");
            return;
        }

        BufferedImage image = ImageIO.read(sourceTexture.toFile());
        if (image == null) {
            System.out.println("[CROSS] " + item.getKey() + " : image illisible -> " + sourceTexture);
            return;
        }

        String geometryId = "geometry." + item.getNamespace() + "."
                + item.getKey().replace('/', '.');

        String json = TEMPLATE_CROSS_GEOMETRY
                .replace("<geometry>", geometryId)
                .replace("<texture_width>", String.valueOf(image.getWidth()))
                .replace("<texture_height>", String.valueOf(image.getHeight()));

        JsonObject geometry = JsonUtils.parseJson(json);
        if (geometry == null) {
            System.out.println("geometry null");
            return;
        }

        writeJsonFile(geometryPath(bedrockRootPath, item), geometry);

        Path texturePath = atlasTexturePath(bedrockRootPath, item);
        Files.createDirectories(texturePath.getParent());
        ImageUtils.writePng(image, texturePath);
    }

    private Path geometryPath(Path bedrockRootPath, ItemEntry item) {
        return bedrockRootPath
                .resolve("models/entity/attachable")
                .resolve(item.getNamespace())
                .resolve(item.getKey() + ".geo.json");
    }

    private Path atlasTexturePath(Path bedrockRootPath, ItemEntry item) {
        return bedrockRootPath
                .resolve("textures")
                .resolve(item.getNamespace())
                .resolve("atlas")
                .resolve(item.getKey() + ".png");
    }

    private JsonObject createBlockGeometry(
            String geometryId,
            ModelTextureAtlas atlas,
            Map<String, String> faceTextures
    ) {
        String json = TEMPLATE_BLOCK_GEOMETRY
                .replace("<geometry>", geometryId)
                .replace("<texture_width>", String.valueOf(atlas.width()))
                .replace("<texture_height>", String.valueOf(atlas.height()));

        for (Map.Entry<String, String> faceEntry : faceTextures.entrySet()) {
            ModelTextureAtlas.Sprite sprite = atlas.sprite(faceEntry.getKey());

            if (sprite == null) {
                sprite = new ModelTextureAtlas.Sprite(0, 0, 16, 16);
            }

            json = json
                    .replace("<" + faceEntry.getKey() + "_x>", String.valueOf(sprite.x()))
                    .replace("<" + faceEntry.getKey() + "_y>", String.valueOf(sprite.y()))
                    .replace("<" + faceEntry.getKey() + "_width>", String.valueOf(sprite.width()))
                    .replace("<" + faceEntry.getKey() + "_height>", String.valueOf(sprite.height()));
        }

        return JsonUtils.parseJson(json);
    }
}
