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

public class BlockModelAttachableWriter extends PackWriter {
    private static final String TEMPLATE_ATTACHABLE = """
            {
                "format_version": "<version>",
                "minecraft:attachable": {
                    "description": {
                        "identifier": "<identifier>",
                        "materials": {
                            "default": "entity_alphatest",
                            "enchanted": "entity_alphatest_glint"
                        },
                        "textures": {
                            "default": "<texture>",
                            "enchanted": "textures/misc/enchanted_item_glint"
                        },
                        "geometry": {
                            "default": "<geometry>"
                        },
                        "scripts": {
                            "pre_animation": [
                                "v.main_hand = c.item_slot == 'main_hand';",
                                "v.off_hand = c.item_slot == 'off_hand';"
                            ],
                            "animate": [
                                {
                                    "thirdperson_main_hand": "v.main_hand && !c.is_first_person"
                                },
                                {
                                    "thirdperson_off_hand": "v.off_hand && !c.is_first_person"
                                },
                                {
                                    "firstperson_main_hand": "v.main_hand && c.is_first_person"
                                },
                                {
                                    "firstperson_off_hand": "v.off_hand && c.is_first_person"
                                }
                            ]
                        },
                        "animations": {
                            "thirdperson_main_hand": "<animation>.third_person",
                            "thirdperson_off_hand": "<animation>.third_person",
                            "firstperson_main_hand": "<animation>.first_person",
                            "firstperson_off_hand": "<animation>.first_person_off"
                        },
                        "render_controllers": [
                            "controller.render.item_default"
                        ]
                    }
                }
            }
            """;
    private final List<ItemEntry> items;

    public BlockModelAttachableWriter(List<ItemEntry> items) {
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

            JsonObject root = JsonUtils.parseJson(
                    TEMPLATE_ATTACHABLE
                            .replace("<version>", VersionFile.ATTACHABLE.getVersion())
                            .replace("<identifier>", "geyser_custom:" + item.getKey())
                            .replace("<texture>", "textures/" + item.getNamespace()
                                    + "/atlas/" + item.getKey())
                            .replace("<geometry>", "geometry." + item.getNamespace()
                                    + "." + item.getKey().replace('/', '.'))
                            .replace("<animation>", animationId)
            );

            if (root == null) continue;

            Path outputFile = bedrockRootPath
                    .resolve("attachables")
                    .resolve(item.getNamespace())
                    .resolve(item.getKey() + ".json");

            writeJsonFile(outputFile, root);
        }
    }
}
