package fr.openmc.riftengine.core.managers.converter.writers.glyph.icons;

import fr.openmc.core.OMCRegistry;
import fr.openmc.riftengine.api.scanner.icons.IconEntry;
import fr.openmc.riftengine.core.RiftLog;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.RiftRegistry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.chestgui.ChestScreenWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.chestgui.ResolvedChestGui;
import fr.openmc.riftengine.core.registry.glyphs.types.IconGlyph;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Writer qui gère la prise en charge des icons/emojis ("font_images" d'items adder)
 */
public class IconsWriter extends PackWriter {

    private final Path itemsAdderContentsPath;

    public IconsWriter(Path itemsAdderContentsPath) {
        this.itemsAdderContentsPath = itemsAdderContentsPath;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws IOException {
        IconsTypeConfig forcedType = IconsTypeConfig.load(RiftPlugin.getInstance().CONFIG_FOLDER
                .resolve("icons_types.yml"));

        List<IconEntry> entries;
        try {
            entries = new ArrayList<>(OMCRegistry.SCANNERS.ICONS.scan(itemsAdderContentsPath));
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors du scan des contents d'items adder " + e.getMessage(), e);
        }
        entries.sort(Comparator.comparing(IconEntry::namespacedId));

        int skipped = 0;
        for (IconEntry entry : entries) {
            Path imagePath = entry.path().apply(javaRootPath);

            if (!Files.exists(imagePath)) {
                RiftLog.IMAGE_NOT_FOUND.send(entry.namespacedId(), imagePath);
                skipped++;
                continue;
            }

            BufferedImage image = null;
            try {
                image = ImageIO.read(imagePath.toFile());
            } catch (IOException ignored) {}

            if (image == null) {
                RiftLog.ERROR_READING.send(entry.namespacedId());
                skipped++;
                continue;
            }

            IconsType type = forcedType.get(entry.namespacedId());
            if (type == null) type = IconsType.detect(image.getWidth(), image.getHeight());

            if (type == IconsType.MENU_GUI) {
                ChestScreenWriter.chestGuis.add(new ResolvedChestGui(entry, image.getWidth(), image.getHeight()));
                continue;
            }

            RiftLog.DETECTED_AS.send(entry.namespacedId(), image.getWidth(), image.getHeight(), type);
            Dimension size = type.finalSize(entry, image.getWidth(), image.getHeight());
            int shiftY = entry.yPosition() == null ? 0 : (int) Math.round(
                    entry.yPosition() * (type.yOffset(entry, size.height) / (double) size.height));

            RiftRegistry.GLYPHS.allocate(entry.namespacedId(), image, size.width, size.height, shiftY,
                    (id, page, row, col) -> new IconGlyph(id, page, row, col, entry));
        }

        if (skipped > 0)
            RiftLog.ICON_SKIPPED.send(skipped, entries.size());
    }
}