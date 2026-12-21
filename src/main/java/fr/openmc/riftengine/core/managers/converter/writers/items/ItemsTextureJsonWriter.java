package fr.openmc.riftengine.core.managers.converter.writers.items;

import com.google.gson.JsonObject;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.resolvers.items.ResolvedItemResource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Ecrit le item_texture.json qui sert grosso modo a relier les textures aux items (une ref = une resource)
 */
public class ItemsTextureJsonWriter extends PackWriter {
    private final List<ItemEntry> items;
    private final ItemResourceResolver resolver;
    private static final String OUTPUT_FILE = "textures/item_texture.json";


    public ItemsTextureJsonWriter(List<ItemEntry> items, ItemResourceResolver resolver) {
        this.items = items;
        this.resolver = resolver;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws IOException {
        JsonObject root = new JsonObject();
        JsonObject textureData = new JsonObject();

        for (ItemEntry itemEntry : items) {
            List<ResolvedItemResource> resolvedItemResources = resolver.resolve(javaRootPath, itemEntry);

            if (itemEntry.getBehaviour().isBlock() || (itemEntry.getModel().hasModel() && !itemEntry.getModel().isVanillaModel())) {
                JsonObject itemData = new JsonObject();
                itemData.addProperty("textures", "textures/rf_icon/" + resolver.resolveBedrockIdentifier(itemEntry) + "_icon");
                textureData.add(resolver.resolveBedrockIdentifier(itemEntry) + "_icon", itemData);
                continue;
            }

            if (resolvedItemResources.isEmpty()) {
                JsonObject itemData = new JsonObject();
                String texture = itemEntry.getBehaviour().isArmor()
                        ? "textures/items/" + itemEntry.getMaterial().name().toLowerCase()
                        : "textures/misc/missing_texture";
                itemData.addProperty("textures", texture);
                textureData.add(resolver.resolveBedrockIdentifier(itemEntry), itemData);
                continue;
            }

            for (ResolvedItemResource resource : resolvedItemResources) {
                JsonObject itemData = new JsonObject();
                itemData.addProperty("textures", resource.bedrockTexturePath());
                textureData.add(resource.bedrockIdentifier(), itemData);
            }
        }

        root.addProperty("texture_name", "atlas.items");
        root.add("texture_data", textureData);

        Path outputFile = bedrockRootPath.resolve(OUTPUT_FILE);
        this.writeJsonFile(outputFile, root);
    }
}
