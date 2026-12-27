package fr.openmc.riftengine.core.managers.converter.writers.glyph.font;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.openmc.riftengine.api.utils.IdentifierUtils;
import fr.openmc.riftengine.core.RiftRegistry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.registry.glyphs.types.FontGlyph;
import fr.openmc.riftengine.core.utils.ScanUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * écrit pas réelement dans un dossier fonts dans le resourcepack bedorck,
 * aucun support de font sur bedrock, donc on passe par les glyphs.
 * et faut pas oublier de le modifier sur le coté du client
 */
public class FontWriter extends PackWriter {
    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws IOException {
        List<Path> fonts = ScanUtils.scanAllPath(javaRootPath, "font").stream().sorted().toList();

        for (Path fontFile : fonts) {
            if (isMinecraftFont(fontFile)) continue;
            if (!fontFile.getFileName().toString().endsWith(".json")) continue;

            try (Reader reader = Files.newBufferedReader(fontFile)) {
                JsonObject fontJson = JsonParser.parseReader(reader).getAsJsonObject();

                // todo : support les autres providers (space, TTF, ...)
                for (JsonElement element : fontJson.getAsJsonArray("providers")) {
                    JsonObject provider = element.getAsJsonObject();
                    if (provider.get("type").getAsString().equals("bitmap")) {
                        readBitmap(provider, javaRootPath);
                    }
                }
            } catch (Exception e) {
                throw new IOException("Erreur lors de la lecture du fichier font " + fontFile, e);
            }
        }
    }

    private void readBitmap(JsonObject provider, Path javaRootPath) throws IOException {
        String file = IdentifierUtils.normalizeId(provider.get("file").getAsString());
        String[] parts = file.split(":");
        String fontId = parts[parts.length - 1].replace("font/", "").replace(".png", "");

        Path png = IdentifierUtils.resolveTextureId(javaRootPath, file);
        BufferedImage sheet = ImageIO.read(png.toFile());
        if (sheet == null)
            throw new IOException("Image nulle " + png);

        var chars = provider.getAsJsonArray("chars");
        String firstRow = chars.get(0).getAsString();
        int width = sheet.getWidth() / firstRow.codePointCount(0, firstRow.length());
        int height = sheet.getHeight() / chars.size();

        for (FontChar.InternalFontChar pos : FontChar.extractCharPositions(chars)) {
            BufferedImage cell = sheet.getSubimage(
                    pos.col() * width, pos.row() * height, width, height);
            String id = parts[0] + ":" + fontId + ":" + pos.character();
            RiftRegistry.GLYPHS.allocate(id, cell, FontGlyph::new);
        }
    }

    private boolean isMinecraftFont(Path fontFile) {
        Path namespaceDir = fontFile.getParent().getParent();
        if (namespaceDir == null) return false;
        return namespaceDir.getFileName().toString().equals("minecraft");
    }
}