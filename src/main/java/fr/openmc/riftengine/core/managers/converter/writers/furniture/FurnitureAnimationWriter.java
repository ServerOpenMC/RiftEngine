package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.utils.VersionFile;
import fr.openmc.riftengine.core.utils.model.JavaModelToGeometryConverter;

import java.nio.file.Path;
import java.util.Map;

public class FurnitureAnimationWriter extends PackWriter {

    private final Map<String, FurnitureEntry> furnitures;

    public FurnitureAnimationWriter(Map<String, FurnitureEntry> furnitures) {
        this.furnitures = furnitures;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        if (furnitures.isEmpty()) return;

        JsonObject rotation = new JsonObject();
        rotation.addProperty("loop", true);

        JsonObject bones = new JsonObject();
        JsonObject rootX = new JsonObject();

        JsonArray angles = new JsonArray();
        angles.add(90);
        angles.add(0);
        angles.add(0);

        rootX.add("rotation", angles);
        bones.add(JavaModelToGeometryConverter.ROOT_BONE + "_x", rootX);
        rotation.add("bones", bones);

        JsonObject animations = new JsonObject();
        animations.add("animation.riftengine.furniture_rotation", rotation);

        JsonObject root = new JsonObject();
        root.addProperty("format_version", VersionFile.ANIMATION.getVersion());
        root.add("animations", animations);

        writeJsonFile(
                bedrockRootPath.resolve("animations")
                        .resolve("furniture.animation.json"),
                root
        );
    }
}