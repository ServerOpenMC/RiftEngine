package fr.openmc.riftengine.core.managers.converter.writers.items.specials.skulls;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.openmc.core.utils.YmlUtils;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.core.RiftLog;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.utils.PathUtils;
import fr.openmc.riftengine.core.utils.VersionFile;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class SkullMappingWriter extends PackWriter {
    private final Set<String> fileBase64 = new HashSet<>(Set.of(
            "OpenMC/heads.yml"
    ));

    private static final String OUTPUT_FILE = "custom_mappings/custom_skulls.json";

    private final List<ItemEntry> items;

    public SkullMappingWriter(List<ItemEntry> items) {
        this.items = items;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws Exception {
        Set<String> textures = new LinkedHashSet<>();

        for (ItemEntry item : items) {
            if (item.getMaterial() != Material.PLAYER_HEAD) continue;

            try {
                Path jsonPath = item.getComponentsNbtFile();

                if (jsonPath == null || !Files.isRegularFile(jsonPath)) continue;

                String texture = extractTexture(jsonPath);

                if (texture != null && !texture.isBlank())
                    textures.add(texture);

            } catch (Exception exception) {
                RiftLog.SKULL_ERROR.send(item.namespacedId(), exception);
            }
        }

        JsonObject root = new JsonObject();
        root.addProperty("format_version", VersionFile.SKULL_MAPPING.getVersion());

        JsonObject skulls = new JsonObject();

        JsonArray profiles = new JsonArray();
        textures.forEach(profiles::add);

        for (String fileBase64 : fileBase64) {
            Path headsPath = PathUtils.getPluginsPath(RiftPlugin.getInstance().getDataPath())
                    .resolve(fileBase64);

            if (!headsPath.toFile().exists()) {
                RiftLog.SKULL_PATH_NOT_FOUND.send(fileBase64);
                continue;
            }

            Map<String, Object> map = YmlUtils.loadYml(headsPath);
            List<String> heads = YmlUtils.getStringList(map, "heads");
            heads.forEach(profiles::add);
            textures.addAll(heads);
        }

        skulls.add("profile", profiles);

        JsonArray uuids = new JsonArray();
        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
            uuids.add(player.getUniqueId().toString());
            textures.add(player.getUniqueId().toString());
        }
        skulls.add("uuid", uuids);

        root.add("skulls", skulls);

        Path outputFile = PathUtils.getGeyserPath(RiftPlugin.getInstance().getDataPath()).resolve(OUTPUT_FILE);

        writeJsonFile(outputFile, root);
        writeJsonFile(RiftPlugin.getInstance().getOutputDir().resolve(OUTPUT_FILE), root);

        RiftLog.SKULL_GENERATED.send(textures.size());
    }

    private String extractTexture(Path jsonPath) throws Exception {
        JsonElement element = JsonParser.parseString(
                Files.readString(jsonPath)
        );

        if (!element.isJsonObject()) return null;

        JsonObject root = element.getAsJsonObject();

        if (!root.has("components")
                || !root.get("components").isJsonObject())
            return null;

        JsonObject components = root.getAsJsonObject("components");

        if (!components.has("profile")
                || !components.get("profile").isJsonObject())
            return null;

        JsonObject profile = components.getAsJsonObject("profile");

        if (!profile.has("properties")
                || !profile.get("properties").isJsonArray())
            return null;

        JsonArray properties = profile.getAsJsonArray("properties");

        for (JsonElement propertyElement : properties) {
            if (!propertyElement.isJsonObject()) continue;

            JsonObject property = propertyElement.getAsJsonObject();

            if (!property.has("name")
                    || !property.get("name").getAsString().equals("textures"))
                continue;

            if (!property.has("value")) continue;

            return property.get("value").getAsString();
        }

        return null;
    }
}
