package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;

import java.nio.file.Path;
import java.util.Map;

/**
 * Ecrit le entity/namespace/key.entity.json qui gere l'entité de la furniture
 */
public class FurnitureEntityWriter extends PackWriter {
    private final Map<String, FurnitureEntry> furnitures;

    public FurnitureEntityWriter(Map<String, FurnitureEntry> furnitures) {
        this.furnitures = furnitures;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        for (FurnitureEntry furniture : furnitures.values()) {
            System.out.println("furniture " + furniture.entityId());
            writeJsonFile(furniture.entityPath(bedrockRootPath), createEntity(furniture));
        }
    }

    private JsonObject createEntity(FurnitureEntry furniture) {
        JsonObject description = new JsonObject();
        description.addProperty("identifier", furniture.entityId());
        description.add("materials", defaultOf("entity_alphatest"));
        description.add("textures", defaultOf(furniture.textureRef()));
        description.add("geometry", defaultOf(furniture.geometryId()));

        JsonArray renderControllers = new JsonArray();
        renderControllers.add("controller.render.default");
        description.add("render_controllers", renderControllers);

        JsonObject clientEntity = new JsonObject();
        clientEntity.add("description", description);

        JsonObject root = new JsonObject();
        root.addProperty("format_version", "1.10.0");
        root.add("minecraft:client_entity", clientEntity);
        return root;
    }

    private JsonObject defaultOf(String value) {
        JsonObject json = new JsonObject();
        json.addProperty("default", value);
        return json;
    }
}