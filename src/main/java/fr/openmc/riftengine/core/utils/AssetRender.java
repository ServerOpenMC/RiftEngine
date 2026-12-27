package fr.openmc.riftengine.core.utils;

import dev.simplified.collection.Concurrent;
import dev.simplified.image.ImageData;
import dev.simplified.image.ImageFactory;
import dev.simplified.image.ImageFormat;
import dev.simplified.image.pixel.Background;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import lib.minecraft.renderer.AtlasRenderer;
import lib.minecraft.renderer.PlayerRenderer;
import lib.minecraft.renderer.call.request.*;
import lib.minecraft.renderer.content.client.ClientAcquisition;
import lib.minecraft.renderer.content.client.ClientAssets;
import lib.minecraft.renderer.content.client.ClientOptions;
import lib.minecraft.renderer.content.index.RendererContext;
import lombok.Getter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class AssetRender {
    private static final int TILE = 128;
    private static final int COLUMNS = 100;

    @Getter
    private final RendererContext context;

    private final Map<String, Integer> tileIndex = new LinkedHashMap<>();
    private final BufferedImage atlas;

    public AssetRender(File javaResourcePack, Path outputDir) throws IOException {
        ClientOptions clientOptions = ClientOptions.builder()
                .version("26.3")
                .texturePacks(Concurrent.newList(javaResourcePack))
                .build();
        ClientAssets assets = ClientAcquisition.acquire(clientOptions);
        this.context = RendererContext.load(assets);

        int[] next = {0};
        AtlasOptions options = AtlasOptions.builder()
                .filter(id -> {
                    if (id.startsWith("minecraft:")) return false;
                    System.out.println("id " + id);
                    tileIndex.putIfAbsent(id, next[0]);
                    next[0]++;
                    return true;
                })
                .tileSize(TILE)
                .columns(COLUMNS)
                .background(Background.TRANSPARENT)
                .progressLogging(false)
                .build();

        ImageData imageData = new AtlasRenderer(context)
                .render(options)
                .image();

        File atlasFile = outputDir.resolve("atlas_2d_icons.png").toFile();
        Files.deleteIfExists(atlasFile.toPath());
        ImageFactory.toFile(imageData, ImageFormat.PNG, atlasFile);
        this.atlas = ImageIO.read(atlasFile);
    }

    public String getModel(ItemEntry entry) {
        String modelId = entry.getModel().modelId();
        if (modelId != null && tileIndex.containsKey(modelId)) return modelId;

        String[] parts = entry.namespacedId().split(":", 2);
        String key = parts[1];
        String[] testModelName = {parts[0] + ":", "_iainternal:item_context/" + parts[0] + "/"};

        for (String prefix : testModelName) {
            for (String id : tileIndex.keySet()) {
                if (id.startsWith(prefix)
                        && id.substring(prefix.length()).replace('/', '_').equals(key)) return id;
            }
        }

        for (String prefix : testModelName) {
            for (String id : tileIndex.keySet()) {
                if (id.startsWith(prefix) && id.endsWith("/" + key)) return id;
            }
        }
        return null;
    }

    public ImageData getSteveSkullFace() {
        PlayerOptions options = PlayerOptions.builder()
                .type(PlayerOptions.Type.SKULL)
                .dimension(PlayerOptions.Dimension.TWO_D)
                .skin(SkinOptions.builder()
                        .skin(TextureOptions.builder().id("minecraft:entity/player/wide/steve").build())
                        .build())
                .output(OutputOptions.builder()
                        .canvasSize(8)
                        .supersample(1)
                        .build())
                .build();

        return new PlayerRenderer(context).render(options).image();
    }

    public ImageData getSkullFace(String skinUrl) {
        PlayerOptions options = PlayerOptions.builder()
                .type(PlayerOptions.Type.SKULL)
                .dimension(PlayerOptions.Dimension.TWO_D)
                .skin(SkinOptions.builder()
                        .skin(TextureOptions.builder().url(skinUrl).build())
                        .build())
                .output(OutputOptions.builder()
                        .canvasSize(8)
                        .supersample(1)
                        .build())
                .build();

        return new PlayerRenderer(context).render(options).image();
    }

    public BufferedImage getIcon(String modelId) {
        Integer i = tileIndex.get(modelId);
        if (i == null) return null;
        int x = (i % COLUMNS) * TILE, y = (i / COLUMNS) * TILE;
        if (x + TILE > atlas.getWidth() || y + TILE > atlas.getHeight()) return null;
        return atlas.getSubimage(x, y, TILE, TILE);
    }
}