package fr.openmc.riftengine.core.resolvers.block;

import com.google.gson.JsonObject;

public record ResolvedBlockGeometry(
        String geometryId,
        String geometryPath,
        String atlasTexturePath,
        JsonObject geometryJson
) {}
