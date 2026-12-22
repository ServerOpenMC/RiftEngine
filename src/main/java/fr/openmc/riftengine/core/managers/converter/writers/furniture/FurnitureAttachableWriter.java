package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.FurnitureEntityType;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;

import java.nio.file.Path;
import java.util.Map;

public class FurnitureAttachableWriter extends PackWriter {

    private final Map<String, FurnitureEntry> furnitures;
    private final ItemResourceResolver resolver;

    public FurnitureAttachableWriter(Map<String, FurnitureEntry> furnitures, ItemResourceResolver resolver) {
        this.furnitures = furnitures;
        this.resolver = resolver;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        for (FurnitureEntry furniture : furnitures.values()) {
            String bedrockIdentifier = resolver.resolveBedrockIdentifier(
                    furniture.item(),
                    ItemEntry.DEFAULT_STATE
            );

            if (bedrockIdentifier == null) continue;

            for (boolean wall : new boolean[]{false, true}) {
                String id = bedrockIdentifier + (wall ? "_wall" : "_floor");

                writeJsonFile(
                        bedrockRootPath.resolve("attachables").resolve(id + ".json"),
                        createAttachable(furniture, id, wall)
                );
            }

            if (furniture.behaviour().entity() == FurnitureEntityType.ITEM_FRAME) {
                // Plafond
                String id = bedrockIdentifier + "_ceiling";
                JsonObject attachable = createAttachable(furniture, id, false);
                attachable.getAsJsonObject("minecraft:attachable")
                        .getAsJsonObject("description")
                        .add("geometry", defaultOf(furniture.geometryId() + "_ceiling"));

                writeJsonFile(bedrockRootPath.resolve("attachables").resolve(id + ".json"), attachable);

                // Mur
                String wallId = bedrockIdentifier + "_wall";
                JsonObject wall = createAttachable(furniture, wallId, false);
                wall.getAsJsonObject("minecraft:attachable")
                        .getAsJsonObject("description")
                        .add("geometry", defaultOf(furniture.geometryId() + "_wall"));

                writeJsonFile(bedrockRootPath.resolve("attachables").resolve(wallId + ".json"), wall);
            }
        }
    }

    private JsonObject createAttachable(FurnitureEntry furniture, String bedrockIdentifier, boolean wall) {
        JsonObject description = new JsonObject();
        description.addProperty("identifier",
                "geyser_custom:" + bedrockIdentifier);

        JsonObject materials = new JsonObject();
        materials.addProperty("default", "entity_alphatest");
        materials.addProperty("enchanted", "entity_alphatest_glint");
        description.add("materials", materials);

        JsonObject textures = new JsonObject();
        textures.addProperty("default", furniture.textureRef());
        textures.addProperty("enchanted", "textures/misc/enchanted_item_glint");
        description.add("textures", textures);
        description.add("geometry", defaultOf(furniture.geometryId() + "_furniture"));

        if (wall) {
            JsonObject animations = new JsonObject();
            animations.addProperty("furniture_rotation", "animation.riftengine.furniture_rotation");
            description.add("animations", animations);

            JsonArray animate = new JsonArray();
            animate.add("furniture_rotation");

            JsonObject scripts = new JsonObject();
            scripts.add("animate", animate);
            description.add("scripts", scripts);
        }

        JsonArray renderControllers = new JsonArray();
        renderControllers.add("controller.render.item_default");
        description.add("render_controllers", renderControllers);

        JsonObject attachable = new JsonObject();
        attachable.add("description", description);

        JsonObject root = new JsonObject();
        root.addProperty("format_version", "1.21.50");
        root.add("minecraft:attachable", attachable);

        return root;
    }

    private JsonObject defaultOf(String value) {
        JsonObject json = new JsonObject();
        json.addProperty("default", value);
        return json;
    }
}