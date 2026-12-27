package fr.openmc.riftengine.core.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.openmc.riftengine.core.RiftLog;
import org.geysermc.floodgate.api.FloodgateApi;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.UUID;
import java.util.stream.Collectors;

public class BedrockPlayerSkinUtils {
    public static String extractTextureId(String textureUrl) {
        if (textureUrl == null || textureUrl.isBlank())
            return null;

        String prefix = "textures.minecraft.net/texture/";

        int index = textureUrl.indexOf(prefix);

        if (index == -1)
            return null;

        return textureUrl.substring(index + prefix.length());
    }

    public static String getTextureId(UUID playerUUID) {
        FloodgateApi floodgateApi = FloodgateApi.getInstance();

        if (!floodgateApi.isFloodgatePlayer(playerUUID))
            return null;

        String xuid = floodgateApi.getPlayer(playerUUID).getXuid();

        try {
            HttpURLConnection connection = (HttpURLConnection)
                    URI.create("https://api.geysermc.org/v2/skin/" + xuid)
                            .toURL()
                            .openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            try {
                if (connection.getResponseCode() != 200) return null;

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()))) {

                    String response = reader.lines()
                            .collect(Collectors.joining());

                    JsonObject json = JsonParser.parseString(response)
                            .getAsJsonObject();

                    if (!json.has("texture_id") || json.get("texture_id").isJsonNull())
                        return null;

                    return json.get("texture_id").getAsString();
                }
            } finally {
                connection.disconnect();
            }

        } catch (Exception e) {
            RiftLog.SKIN_NOT_SAVED.send(e);
            return null;
        }
    }

    public static String getTextureUrl(UUID playerUUID) {
        String textureId = getTextureId(playerUUID);

        if (textureId == null) return null;

        return "https://textures.minecraft.net/texture/" + textureId;
    }
}