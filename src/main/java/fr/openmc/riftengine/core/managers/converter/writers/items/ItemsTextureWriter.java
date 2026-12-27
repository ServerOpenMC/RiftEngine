package fr.openmc.riftengine.core.managers.converter.writers.items;

import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.utils.IdentifierUtils;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.resolvers.items.ResolvedItemResource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class ItemsTextureWriter extends PackWriter {
    private final List<ItemEntry> items;
    private final ItemResourceResolver resolver;

    public ItemsTextureWriter(List<ItemEntry> items, ItemResourceResolver resolver) {
        this.items = items;
        this.resolver = resolver;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws IOException {
        for (ItemEntry itemEntry : items) {
            List<ResolvedItemResource> resources = resolver.resolve(javaRootPath, itemEntry);

            for (ResolvedItemResource resource : resources) {
                if (resource.isVanilla()) continue;

                if (itemEntry.getBehaviour().isBlock()) continue;

                Path outputFile = bedrockRootPath.resolve(IdentifierUtils.toBedrockTexturePath(resource.bedrockTexturePath()));
                this.copyFile(resource.sourcePath(), outputFile);
            }
        }
    }
}