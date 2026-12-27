package fr.openmc.riftengine.core.managers.skull;

import com.comphenix.protocol.ProtocolLibrary;
import fr.openmc.riftengine.core.RiftLog;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.utils.BedrockPlayerSkinUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.geysermc.floodgate.api.FloodgateApi;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.*;

public final class SkullGlyphManager implements Listener {
    private final File skinsFile;
    private final YamlConfiguration skins; // uuid -> URL du skin
    private final Map<String, Character> glyphs = new HashMap<>(); // URL -> caractère
    private String defaultGlyph = "";

    public SkullGlyphManager() {
        this.skinsFile = new File(RiftPlugin.getInstance().getDataFolder(), "head_skins.yml");
        this.skins = YamlConfiguration.loadConfiguration(skinsFile);

        ProtocolLibrary.getProtocolManager().addPacketListener(
                new SkullPacketListener(RiftPlugin.getInstance(), this));

        start();
    }

    public void start() {
        RiftPlugin.getInstance().registerListener(this);
        Bukkit.getOnlinePlayers().forEach(this::saveSkin);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        saveSkin(event.getPlayer());
    }

    private void saveSkin(Player player) {
        FloodgateApi floodgateApi = FloodgateApi.getInstance();

        URL skin = player.getPlayerProfile().getTextures().getSkin();

        if (floodgateApi.isFloodgatePlayer(player.getUniqueId())) {
            String textureUrl = BedrockPlayerSkinUtils.getTextureUrl(player.getUniqueId());

            if (textureUrl == null) return;

            try {
                skin = URI.create(textureUrl).toURL();
            } catch (MalformedURLException e) {
                RiftLog.SKIN_NOT_SAVED.send(e);
            }
        }

        if (skin == null) return;

        String key = player.getUniqueId().toString();

        if (skin.toString().equals(skins.getString(key))) return;

        skins.set(key, skin.toString());

        try {
            skins.save(skinsFile);
        } catch (IOException e) {
            RiftLog.SKIN_NOT_SAVED.send(e);
        }
    }

    public Set<String> getSkinUrls() {
        Set<String> urls = new LinkedHashSet<>();
        for (String key : skins.getKeys(false))
            urls.add(skins.getString(key));
        return urls;
    }

    public String getSkinUrl(UUID uuid) {
        return skins.getString(uuid.toString());
    }

    public void clearGlyphs() {
        glyphs.clear();
        defaultGlyph = "";
    }

    public void setDefaultGlyph(char glyph) {
        defaultGlyph = String.valueOf(glyph);
    }

    public void assignGlyph(String skinUrl, char glyph) {
        glyphs.put(skinUrl, glyph);
    }

    public String glyphFor(String skinUrl) {
        Character glyph = glyphs.get(skinUrl);

        return glyph == null ? defaultGlyph : glyph.toString();
    }
}