package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.scanner.items.entry.behaviours.furniture.FurnitureEntityType;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.utils.VersionFile;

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
            String id = resolver.resolveBedrockIdentifier(furniture.item(), ItemEntry.DEFAULT_STATE);
            if (id == null) continue;

            String base = furniture.geometryId();

            writeAttachable(bedrockRootPath, furniture, id + "_floor", base + "_furniture", false);

            if (furniture.behaviour().entity() == FurnitureEntityType.ITEM_FRAME) {
                writeAttachable(bedrockRootPath, furniture, id + "_wall", base + "_wall", false);
                writeAttachable(bedrockRootPath, furniture, id + "_ceiling", base + "_ceiling", false);
            } else {
                writeAttachable(bedrockRootPath, furniture, id + "_wall", base + "_furniture", true);
            }
        }
    }

    private void writeAttachable(Path bedrockRootPath, FurnitureEntry furniture,
                                 String id, String geometry, boolean rotate) throws Exception {
        JsonObject description = new JsonObject();
        description.addProperty("identifier", "geyser_custom:" + id);

        JsonObject materials = new JsonObject();
        materials.addProperty("default", "entity_alphatest");
        materials.addProperty("glass", "entity_alphablend");
        materials.addProperty("enchanted", "entity_alphatest_glint");
        description.add("materials", materials);

        JsonObject textures = new JsonObject();
        textures.addProperty("default", furniture.textureRef());
        textures.addProperty("enchanted", "textures/misc/enchanted_item_glint");
        description.add("textures", textures);

        JsonObject geometries = new JsonObject();
        geometries.addProperty("default", geometry);
        description.add("geometry", geometries);

        if (rotate) {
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
        renderControllers.add("controller.render.riftengine");
        description.add("render_controllers", renderControllers);

        JsonObject attachable = new JsonObject();
        attachable.add("description", description);

        JsonObject root = new JsonObject();
        root.addProperty("format_version", VersionFile.ATTACHABLE.getVersion());
        root.add("minecraft:attachable", attachable);

        writeJsonFile(bedrockRootPath.resolve("attachables").resolve(id + ".json"), root);
    }
}