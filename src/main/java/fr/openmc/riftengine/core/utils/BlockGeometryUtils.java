package fr.openmc.riftengine.core.utils;

import com.google.gson.JsonObject;
import fr.openmc.core.utils.JsonUtils;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.utils.IdentifierUtils;

import java.nio.file.Path;

public class BlockGeometryUtils {
    public static boolean isCross(String parentModel) {
        if (parentModel == null) return false;
        String parent = IdentifierUtils.normalizeId(parentModel);
        return parent.startsWith("minecraft:") && parentModel.contains("block/cross");
    }

    public static boolean isCross(ItemEntry item) {
        return isCross(item.getGraphics().parent());
    }

    public static String getGeometryBlockFromParent(String parentModel) {
        return isCross(parentModel) ? "minecraft:geometry.cross" : "minecraft:geometry.full_block";
    }

    public static boolean usesItemModel(Path javaRoot, ItemEntry item) {
        if (!item.getModel().hasModel()) return false;

        JsonObject json = JsonUtils.loadJson(
                IdentifierUtils.resolveModelId(javaRoot, item.getModel().modelId()));

        return json != null && json.has("elements") && json.has("display");
    }
}
