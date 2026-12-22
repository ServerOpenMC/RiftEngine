package fr.openmc.riftengine.core.managers.converter.writers.blocks.model;

import com.google.gson.JsonObject;
import fr.openmc.core.utils.JsonUtils;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.block.BlocksBehaviour;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.utils.BlockGeometryUtils;
import fr.openmc.riftengine.core.utils.VersionFile;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BlockModelAnimationWriter extends PackWriter {
    private static final String TEMPLATE_BLOCK_ANIMATION = """
    {
        "format_version": "<version>",
        "animations": {
            "<animation>.third_person": {
                "loop": true,
                "bones": {
                    "bone": {
                        "rotation": [90, 0, 0],
                        "position": [0, 13, -3],
                        "scale": 0.375
                    }
                }
            },
            "<animation>.first_person": {
                "loop": true,
                "bones": {
                    "bone": {
                        "rotation": [90, 60, -40],
                        "position": [0, 18, 0],
                        "scale": 0.6
                    },
                    "bone_z": {
                        "rotation": [0, -47.5, 0]
                    }
                }
            },
            "<animation>.first_person_off": {
                "loop": true,
                "bones": {
                    "bone": {
                        "rotation": [177.75, 5.48, -177.51],
                        "position": [-16.98, 16.71, 14.89],
                        "scale": 0.6
                    },
                    "bone_z": {
                        "rotation": [0, 47.5, 0]
                    }
                }
            }
        }
    }
    """;

    private static final String TEMPLATE_CROSS_ANIMATION = """
    {
        "format_version": "<version>",
        "animations": {
            "<animation>.third_person": {
                "loop": true,
                "bones": {
                    "bone": { "rotation": [0, -90, 25], "position": [0, 13, -3], "scale": 0.5 }
                }
            },
            "<animation>.first_person": {
                "loop": true,
                "bones": {
                    "bone": { "rotation": [125, -45, 90], "position": [0, 14, 2], "scale": 0.7 }
                }
            },
            "<animation>.first_person_off": {
                "loop": true,
                "bones": {
                    "bone": {
                        "rotation": [-2.9, 27.19, 6.44],
                        "position": [-20.21, 18.2, 17.6],
                        "scale": 0.7
                    }
                }
            }
        }
    }
    """;

    private final List<ItemEntry> items;

    public BlockModelAnimationWriter(List<ItemEntry> items) {
        this.items = items;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        Set<String> modelCreated = new HashSet<>();

        for (ItemEntry item : items) {
            if (BlockGeometryUtils.usesItemModel(javaRootPath, item)) continue;
            if (!(item.getBehaviour() instanceof BlocksBehaviour)) continue;

            String modelId = item.namespacedId();
            if (modelId == null || !modelCreated.add(modelId)) continue;

            String animationId = "animation."
                    + item.getNamespace()
                    + "."
                    + item.getKey().replace('/', '.');

            String template = BlockGeometryUtils.isCross(item)
                    ? TEMPLATE_CROSS_ANIMATION
                    : TEMPLATE_BLOCK_ANIMATION;

            String json = template
                    .replace("<version>", VersionFile.ANIMATION.getVersion())
                    .replace("<animation>", animationId);

            JsonObject root = JsonUtils.parseJson(json);
            if (root == null) continue;

            Path output = bedrockRootPath
                    .resolve("animations")
                    .resolve(item.getNamespace())
                    .resolve(item.getKey() + ".animation.json");

            writeJsonFile(output, root);
        }
    }
}
