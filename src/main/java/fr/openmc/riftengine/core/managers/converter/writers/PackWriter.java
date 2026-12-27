package fr.openmc.riftengine.core.managers.converter.writers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import fr.openmc.riftengine.core.utils.AssetRender;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public abstract class PackWriter {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping() // fix des = qui était en caractere unicode
            .create();
    protected AssetRender assetRender;

    public abstract void write(Path bedrockRootPath, Path javaRootPath) throws Exception;

    public void linkAssetRender(AssetRender render) {
        this.assetRender = render;
    }

    protected void writeJsonFile(Path outputFile, JsonObject root) throws IOException {
        this.writeJsonFile(outputFile, root, GSON);
    }

    private void writeJsonFile(Path outputFile, JsonObject root, Gson gson) throws IOException {
        this.writeFile(outputFile, gson.toJson(root));
    }

    protected void writeFile(Path outputFile, String content) throws IOException {
        Files.createDirectories(outputFile.getParent());
        Files.writeString(outputFile, content, StandardCharsets.UTF_8);
    }

    protected void copyFile(Path toCopy, Path where) throws IOException {
        Files.createDirectories(where.getParent());
        Files.copy(toCopy, where, StandardCopyOption.REPLACE_EXISTING);
    }
}
