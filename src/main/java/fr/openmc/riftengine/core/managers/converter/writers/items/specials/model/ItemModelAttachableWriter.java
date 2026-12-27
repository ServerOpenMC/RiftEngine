package fr.openmc.riftengine.core.managers.converter.writers.items.specials.model;

import com.google.gson.JsonObject;
import fr.openmc.core.utils.JsonUtils;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.scanner.items.entry.ItemModel;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.resolvers.items.ResolvedItemResource;
import fr.openmc.riftengine.core.utils.VersionFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ItemModelAttachableWriter extends PackWriter {
    private final List<ItemEntry> items;
    private final ItemResourceResolver resolver;

    public ItemModelAttachableWriter(List<ItemEntry> items, ItemResourceResolver resolver) {
        this.items = items;
        this.resolver = resolver;
    }

    private static final String RENDER_CONTROLLER = """
            {
              "format_version": "<version>",
              "render_controllers": {
                "controller.render.riftengine": {
                  "geometry": "Geometry.default",
                  "materials": [{"*": "Material.default"}, {"glass": "Material.glass"}],
                  "textures": ["Texture.default"]
                }
              }
            }
            """;

    private static final String TEMPLATE_ATTACHABLE = """
            {
                "format_version": "<version>",
                "minecraft:attachable": {
                    "description": {
                        "identifier": "<identifier>",
                        "materials": {
                            "default": "entity_alphatest",
                            "glass": "entity_alphablend",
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
                                "v.off_hand = c.item_slot == 'off_hand';",
                                "v.head = c.item_slot == 'head';"
                            ],
                            "animate": [
                                {"thirdperson_main_hand": "v.main_hand && !c.is_first_person"},
                                {"thirdperson_off_hand": "v.off_hand && !c.is_first_person"},
                                {"thirdperson_head": "v.head && !c.is_first_person"},
                                {"firstperson_main_hand": "v.main_hand && c.is_first_person"},
                                {"firstperson_off_hand": "v.off_hand && c.is_first_person"},
                                {"firstperson_head": "c.is_first_person && v.head"}
                            ]
                        },
                        "animations": {
                            "thirdperson_main_hand": "<animation>.thirdperson_main_hand",
                            "thirdperson_off_hand": "<animation>.thirdperson_off_hand",
                            "thirdperson_head": "<animation>.head",
                            "firstperson_main_hand": "<animation>.firstperson_main_hand",
                            "firstperson_off_hand": "<animation>.firstperson_off_hand",
                            "firstperson_head": "<animation>.disable"
                        },
                        "render_controllers": ["controller.render.riftengine"]
                    }
                }
            }
            """;

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        writeJsonFile(
                bedrockRootPath.resolve("render_controllers")
                        .resolve("riftengine.render_controllers.json"),
                JsonUtils.parseJson(RENDER_CONTROLLER.replace("<version>", VersionFile.RENDER_CONTROLLER.getVersion()))
        );

        for (ItemEntry item : items) {
            if (!item.getModel().hasModel()) continue;

            List<ResolvedItemResource> resolvedItems = resolver.resolve(javaRootPath, item);

            String bedrockIdentifier = resolvedItems.isEmpty()
                    ? resolver.resolveBedrockIdentifier(item, ItemEntry.DEFAULT_STATE)
                    : resolvedItems.getFirst().bedrockIdentifier();

            if (bedrockIdentifier == null) continue;

            ItemModel model = item.getModel();
            if (model.modelId().startsWith("minecraft:")) continue;
            if (!Files.exists(bedrockRootPath.resolve(model.toBedrockModelPath()))) continue;
            if (model.texturesPath(javaRootPath).isEmpty()) continue;

            JsonObject root = JsonUtils.parseJson(TEMPLATE_ATTACHABLE
                    .replace("<version>", VersionFile.ATTACHABLE.getVersion())
                    .replace("<identifier>", "geyser_custom:" + bedrockIdentifier)
                    .replace("<texture>", model.toBedrockAtlasPath())
                    .replace("<geometry>", model.toBedrockGeometryId())
                    .replace("<animation>", model.toBedrockAnimationId())
            );

            writeJsonFile(
                    bedrockRootPath.resolve("attachables").resolve(bedrockIdentifier + ".json"),
                    root
            );
        }
    }
}
