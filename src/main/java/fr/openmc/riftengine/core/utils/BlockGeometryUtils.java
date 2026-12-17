package fr.openmc.riftengine.core.utils;

import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.api.utils.IdentifierUtils;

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
}
