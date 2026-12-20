package fr.openmc.riftengine.core.resolvers.block;

import com.google.gson.JsonObject;
import fr.openmc.core.utils.JsonUtils;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.scanner.items.entry.ItemModel;
import fr.openmc.riftengine.api.utils.IdentifierUtils;
import fr.openmc.riftengine.core.converter.writers.items.specials.model.converter.JavaModelToGeometryConverter;
import fr.openmc.riftengine.core.converter.writers.items.specials.model.converter.ModelTextureAtlas;
import fr.openmc.riftengine.core.registry.resolver.AbstractResolver;

import java.io.IOException;
import java.nio.file.Path;

public class BlockGeometryResolver
        extends AbstractResolver<ItemEntry, ResolvedBlockGeometry> {

    @Override
    public ResolvedBlockGeometry resolve(Path javaRootPath, ItemEntry item) throws IOException {
        ItemModel model = item.getModel();
        if (!model.hasModel() || model.isVanillaModel()) return null;

        Path modelPath = IdentifierUtils.resolveModelId(javaRootPath, model.modelId());
        JsonObject modelJson = JsonUtils.loadJson(modelPath);
        if (modelJson == null) return null;

        ModelTextureAtlas atlas = ModelTextureAtlas.build(javaRootPath, modelJson, model.namespace());
        if (atlas == null) return null;

        String geometryId = model.toBedrockGeometryId() + ".block";

        JsonObject geometry = JavaModelToGeometryConverter.convert(modelJson, geometryId, false, atlas);
        if (geometry == null) return null;

        String[] id = model.modelId().split(":", 2);
        String geometryPath = "models/blocks/" + id[0] + "/" + id[1] + ".geo.json";

        return new ResolvedBlockGeometry(geometryId, geometryPath, model.toBedrockAtlasPath(), geometry);
    }
}
