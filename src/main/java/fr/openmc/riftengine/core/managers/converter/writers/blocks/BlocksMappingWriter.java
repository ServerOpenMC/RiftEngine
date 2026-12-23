package fr.openmc.riftengine.core.managers.converter.writers.blocks;

import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.blocks.BlockStateScanner;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.IABehaviour;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.block.BlocksBehaviour;
import fr.openmc.riftengine.api.utils.IdentifierUtils;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.resolvers.block.BlockGeometryResolver;
import fr.openmc.riftengine.core.resolvers.block.ResolvedBlockGeometry;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.resolvers.items.ResolvedItemResource;
import fr.openmc.riftengine.core.utils.BlockGeometryUtils;
import fr.openmc.riftengine.core.utils.PathUtils;
import fr.openmc.riftengine.core.utils.VersionFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlocksMappingWriter extends PackWriter {
    private final List<ItemEntry> items;
    private final ItemResourceResolver resolver;
    private final BlockGeometryResolver geometryResolver;

    private static final String OUTPUT_FILE = "custom_mappings/ia-blocks-injected.json";

    public BlocksMappingWriter(List<ItemEntry> items, ItemResourceResolver resolver, BlockGeometryResolver geometryResolver) {
        this.items = items;
        this.resolver = resolver;
        this.geometryResolver = geometryResolver;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        JsonObject root = new JsonObject();
        root.addProperty("format_version", VersionFile.BLOCK_MAPPING.getVersion());

        Map<String, JsonObject> blockStatesByBlock = new HashMap<>();

        for (ItemEntry item : items) {
            IABehaviour behaviour = item.getBehaviour();
            if (!behaviour.isBlock()) continue;
            if (!(behaviour instanceof BlocksBehaviour blockBehaviour)) continue;

            List<ResolvedItemResource> resources = resolver.resolve(javaRootPath, item);

            String parentModel = item.getGraphics().parent();
            BlockStateScanner.CustomBlockState state = blockBehaviour.blockState();

            JsonObject def = new JsonObject();
            def.addProperty("name", item.getKey());

            ResolvedBlockGeometry geometry = geometryResolver.resolve(javaRootPath, item);

            if (geometry != null) {
                writeGeometry(bedrockRootPath, geometry);
                def.addProperty("geometry", geometry.geometryId());

                JsonObject materialInstance = new JsonObject();
                materialInstance.add("*", materialObj(item.getKey(), "alpha_test"));
                def.add("material_instances", materialInstance);
            } else {
                def.addProperty("geometry",
                        BlockGeometryUtils.getGeometryBlockFromParent(parentModel)
                );
                def.add("material_instances", createMaterialInstance(item, resources));
            }

            blockStatesByBlock.computeIfAbsent(state.javaBlock(), _ -> new JsonObject())
                    .add(state.state(), def);
        }

        JsonObject blocksSetter = new JsonObject();
        blockStatesByBlock.forEach((javaBlock, overrides) -> {
            JsonObject def = new JsonObject();
            def.addProperty("name", IdentifierUtils.removeNamespace(javaBlock));
            def.addProperty("only_override_states", true);
            def.add("state_overrides", overrides);
            blocksSetter.add(javaBlock, def);
        });
        root.add("blocks", blocksSetter);

        Path outputFile = PathUtils
                .getGeyserPath(RiftPlugin.getInstance().getDataPath())
                .resolve(OUTPUT_FILE);

        Files.deleteIfExists(outputFile);
        this.writeJsonFile(outputFile, root);
        this.writeJsonFile(RiftPlugin.getInstance().getOutputDir().resolve(OUTPUT_FILE), root);
    }

    private void writeGeometry(Path bedrockRootPath, ResolvedBlockGeometry geometry) throws Exception {
        Path outputPath = bedrockRootPath.resolve(geometry.geometryPath());

        Files.createDirectories(outputPath.getParent());
        this.writeJsonFile(outputPath, geometry.geometryJson());
    }

    private JsonObject createMaterialInstance(ItemEntry item, List<ResolvedItemResource> faceResources) {
        JsonObject materialInstance = new JsonObject();

        if (faceResources.isEmpty()) {
            materialInstance.add("*", materialObj(item.getKey()));
            return materialInstance;
        }

        ResolvedItemResource fallback = faceResources.stream()
                .filter(resourceFace -> !resourceFace.state().equals("all"))
                .findFirst()
                .orElse(null);

        if (fallback == null) return materialInstance;

        materialInstance.add("*", materialObj(fallback.bedrockIdentifier()));

        faceResources.forEach(face -> {
            switch (face.state()) {
                case "side" -> List.of("north", "south", "east", "west")
                        .forEach(f -> materialInstance.add(f, materialObj(face.bedrockIdWithState(f))));
                case "up", "down", "north", "south", "east", "west" -> materialInstance.add(face.state(), materialObj(face.bedrockIdentifier()));
                default -> {}
            }
        });

        return materialInstance;
    }

    private JsonObject materialObj(String texture) {
        return materialObj(texture, "alpha_test_single_sided");
    }

    private JsonObject materialObj(String texture, String renderMethod) {
        JsonObject m = new JsonObject();
        m.addProperty("texture", texture);
        m.addProperty("render_method", renderMethod);
        m.addProperty("face_dimming", false);
        m.addProperty("ambient_occlusion", false);
        return m;
    }
}