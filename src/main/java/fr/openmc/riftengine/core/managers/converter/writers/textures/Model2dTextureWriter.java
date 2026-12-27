package fr.openmc.riftengine.core.managers.converter.writers.textures;

import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.core.RiftLog;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.utils.ImageUtils;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class Model2dTextureWriter extends PackWriter {
    private final List<ItemEntry> items;
    private final ItemResourceResolver resolver;

    public Model2dTextureWriter(List<ItemEntry> items, ItemResourceResolver resolver) {
        this.items = items;
        this.resolver = resolver;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws IOException {
        for (ItemEntry itemEntry : items) {
            if (itemEntry.getModel().hasModel()
                    && itemEntry.getModel().modelId().startsWith("minecraft:")) continue;
            if (!itemEntry.getBehaviour().isBlock() && !itemEntry.getModel().hasModel()) continue;

            String model = assetRender.getModel(itemEntry);
            BufferedImage icon = model == null ? null : assetRender.getIcon(model);

            if (icon == null) {
                RiftLog.MODEL_NULL.send(itemEntry.namespacedId());
                continue;
            }

            Path file = bedrockRootPath.resolve("textures/rf_icon/" + resolver.resolveBedrockIdentifier(itemEntry) + "_icon.png");
            ImageUtils.writePng(icon, file);
        }
    }
}
