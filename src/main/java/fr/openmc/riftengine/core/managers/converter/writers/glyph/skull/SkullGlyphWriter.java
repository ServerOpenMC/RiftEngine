package fr.openmc.riftengine.core.managers.converter.writers.glyph.skull;

import fr.openmc.riftengine.core.RiftLog;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.RiftRegistry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.managers.skull.SkullGlyphManager;
import fr.openmc.riftengine.core.registry.glyphs.types.FontGlyph;
import fr.openmc.riftengine.core.utils.AssetRender;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

public class SkullGlyphWriter extends PackWriter {
    private final SkullGlyphManager manager;
    private final AssetRender renderHead;

    public SkullGlyphWriter(AssetRender renderHead) {
        this.manager = RiftPlugin.getInstance().getSkullGlyphManager();
        this.renderHead = renderHead;
    }

    @Override
    public void write(Path bedrockRpDir, Path javaRpDir) throws IOException {
        manager.clearGlyphs();

        BufferedImage steve = renderHead.getSteveSkullFace().toBufferedImage();
        FontGlyph fallback = RiftRegistry.GLYPHS.allocate("skull:default", steve, FontGlyph::new);
        manager.setDefaultGlyph(fallback.getBedrockChar());

        for (String url : manager.getSkinUrls()) {
            try {
                BufferedImage head = renderHead.getSkullFace(url).toBufferedImage();
                FontGlyph glyph = RiftRegistry.GLYPHS.allocate("skull:" + url, head, FontGlyph::new);
                manager.assignGlyph(url, glyph.getBedrockChar());
            } catch (RuntimeException e) {
                RiftLog.SKULL_GLYPH_SKIP.send(url, e);
            }
        }
    }
}