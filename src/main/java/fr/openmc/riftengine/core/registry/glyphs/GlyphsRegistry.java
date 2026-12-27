package fr.openmc.riftengine.core.registry.glyphs;

import fr.openmc.core.bootstrap.registries.KeyedRegistry;
import fr.openmc.core.bootstrap.registries.Registry;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class GlyphsRegistry extends Registry<String, Glyph>
        implements KeyedRegistry<String, Glyph> {
    public static final int GRID_SIZE = 16;
    public static final int MAX_PER_PAGE = GRID_SIZE * GRID_SIZE;

    public static final List<String> SLOT_GLYPH = List.of(
            "E2", "E3", "E4", "E5", "E6", "E7", "E8", "E9", "EA", "EB", "EC", "ED", "EE", "EF",
            "F0", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8");

    private static final int[] CELL_SIZES = {8, 16, 20, 24, 32, 48, 64, 96, 128, 192, 256, 512};

    @FunctionalInterface
    public interface GlyphFactory<T extends Glyph> {
        T create(String namespacedId, String page, int row, int col);
    }

    private record Sprite(BufferedImage image, int x, int y, int width, int height) {}

    private static final class Page {
        private final String id;
        private final int cellSize;
        private final List<Sprite> sprites = new ArrayList<>();

        private Page(String id, int cellSize) {
            this.id = id;
            this.cellSize = cellSize;
        }
    }

    private final List<Page> pages = new ArrayList<>();

    /**
     * Alloue une place ou l'image ne sera pas redimensionnée.
     * @param id identifiant du glyph
     * @param factory la création du glyph
     * @return le glyph créé
     */
    public <T extends Glyph> T allocate(String id, GlyphFactory<T> factory) {
        return place(id, 0, null, factory);
    }

    /**
     * Alloue une place ou l'image ne sera pas placée.
     * @param id identifiant du glyph
     * @param image l'image à afficher
     * @param factory la création du glyph
     * @return le glyph créé
     */
    public <T extends Glyph> T allocate(String id, BufferedImage image, GlyphFactory<T> factory) {
        return allocate(id, image, image.getWidth(), image.getHeight(), 0, factory);
    }

    /**
     * Alloue une place ou l'image pourra être redimensionnée.
     * @param id identifiant du glyph
     * @param image l'image à afficher
     * @param width la largeur de l'image
     * @param height la hauteur de l'image
     * @param shiftY le décalage vertical de l'image
     * @param factory la création du glyph
     * @return le glyph créé
     */
    public <T extends Glyph> T allocate(String id, BufferedImage image, int width, int height,
                                        int shiftY, GlyphFactory<T> factory) {
        int size = cellSize(Math.max(width, height));
        int w = Math.min(size, width);
        int h = Math.min(size, height);
        int y = Math.max(0, Math.min((size - h) / 2 + shiftY, size - h));

        return place(id, size, new Sprite(image, (size - w) / 2, y, w, h), factory);
    }

    private <T extends Glyph> T place(String id, int size, Sprite sprite, GlyphFactory<T> factory) {
        Glyph existing = entries.get(id);
        if (existing != null) return (T) existing;

        Page page = pages.stream()
                .filter(p -> p.cellSize == size && p.sprites.size() < MAX_PER_PAGE)
                .findFirst()
                .orElseGet(() -> newPage(size));

        int cell = page.sprites.size();
        T glyph = factory.create(id, page.id, cell / GRID_SIZE, cell % GRID_SIZE);

        page.sprites.add(sprite);
        entries.put(id, glyph);
        return glyph;
    }

    private Page newPage(int size) {
        if (pages.size() >= SLOT_GLYPH.size())
            throw new IllegalStateException("Plus de page de glyphs disponible.");

        Page page = new Page(SLOT_GLYPH.get(pages.size()), size);
        pages.add(page);
        return page;
    }

    public void writePages(Path bedrockRpDir) throws IOException {
        Path fontDir = Files.createDirectories(bedrockRpDir.resolve("font"));

        for (Page page : pages) {
            if (page.cellSize == 0) continue;

            int size = page.cellSize;
            BufferedImage sheet = new BufferedImage(
                    GRID_SIZE * size, GRID_SIZE * size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = sheet.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            for (int cell = 0; cell < page.sprites.size(); cell++) {
                Sprite sprite = page.sprites.get(cell);
                g2d.drawImage(sprite.image(),
                        (cell % GRID_SIZE) * size + sprite.x(),
                        (cell / GRID_SIZE) * size + sprite.y(),
                        sprite.width(), sprite.height(), null);
            }

            g2d.dispose();
            ImageIO.write(sheet, "png", fontDir.resolve("glyph_" + page.id + ".png").toFile());
        }
    }

    private static int cellSize(int maxDim) {
        for (int size : CELL_SIZES) {
            if (maxDim <= size) return size;
        }
        return CELL_SIZES[CELL_SIZES.length - 1];
    }

    @Override
    public void init() {
    }

    @Override
    public String key(Glyph glyph) {
        return glyph.getNamespacedId();
    }

    public int size() {
        return entries.size();
    }

    public int maxSize() {
        return SLOT_GLYPH.size() * MAX_PER_PAGE;
    }
}