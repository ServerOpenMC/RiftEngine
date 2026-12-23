package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.core.RiftLog;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.utils.model.JavaModelToGeometryConverter;
import fr.openmc.riftengine.core.utils.model.ModelTextureAtlas;

import java.nio.file.Path;
import java.util.Map;

/**
 * Ecrit le models/entity/furniture/namespace/key.geo.json qui gere le model de la furniture
 */
public class FurnitureGeometryWriter extends PackWriter {
    private final Map<String, FurnitureEntry> furnitures;

    public FurnitureGeometryWriter(Map<String, FurnitureEntry> furnitures) {
        this.furnitures = furnitures;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        for (FurnitureEntry furniture : furnitures.values()) {
            JsonObject model = furniture.model();

            ModelTextureAtlas atlas = ModelTextureAtlas.build(javaRootPath, model, furniture.namespace());
            if (atlas == null) {
                RiftLog.FURNITURE_TEXTURE_NOT_RESOLVED.send(furniture.namespacedId());
                continue;
            }

            JsonObject geometry = JavaModelToGeometryConverter.convert(
                    model, furniture.geometryId() + "_furniture", false, atlas);
            if (geometry == null) {
                RiftLog.FURNITURE_GEO_CONVERT.send(furniture.namespacedId());
                continue;
            }

            JsonObject modelDisplay = model.has("display") ? model.getAsJsonObject("display") : null;

            switch (furniture.behaviour().entity()) {
                case ARMOR_STAND -> FurnitureGeometryTransformation.applyArmorStand(
                        geometry, modelDisplay, furniture.behaviour().small());
                case ITEM_FRAME -> {
                    // Sol
                    FurnitureGeometryTransformation.applyItemFrame(geometry, modelDisplay, false);

                    // Mur
                    JsonObject wall = JavaModelToGeometryConverter.convert(
                            model, furniture.geometryId() + "_wall", false, atlas);
                    FurnitureGeometryTransformation.applyWallItemFrame(wall, modelDisplay);

                    Path wallPath = furniture.geometryPath(bedrockRootPath);
                    writeJsonFile(wallPath.resolveSibling("wall_" + wallPath.getFileName()), wall);

                    // plafond
                    JsonObject ceiling = JavaModelToGeometryConverter.convert(
                            model, furniture.geometryId() + "_ceiling", false, atlas);
                    FurnitureGeometryTransformation.applyItemFrame(ceiling, modelDisplay, true);

                    Path path = furniture.geometryPath(bedrockRootPath);
                    writeJsonFile(path.resolveSibling("ceiling_" + path.getFileName()), ceiling);
                }
                default -> FurnitureGeometryTransformation.applyTransformation(
                        geometry, furniture.behaviour().transformation(), modelDisplay);
            }
            writeJsonFile(furniture.geometryPath(bedrockRootPath), geometry);
        }
    }
}