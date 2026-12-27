package fr.openmc.riftengine.core.managers.converter.writers.furniture;

import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.utils.ImageUtils;
import fr.openmc.riftengine.core.utils.model.ModelTextureAtlas;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Genere le textures/namespace/furniture/key.png qui est toutes les textures de la furniture
 */
public class FurnitureTextureWriter extends PackWriter {
    private final Map<String, FurnitureEntry> furnitures;

    public FurnitureTextureWriter(Map<String, FurnitureEntry> furnitures) {
        this.furnitures = furnitures;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        for (FurnitureEntry furniture : furnitures.values()) {
            ModelTextureAtlas atlas = ModelTextureAtlas.build(javaRootPath, furniture.model(), furniture.namespace());
            if (atlas == null) continue;

            Path texturePath = furniture.texturePath(bedrockRootPath);
            Files.createDirectories(texturePath.getParent());
            ImageUtils.writePng(atlas.getImage(), texturePath);
        }
    }
}