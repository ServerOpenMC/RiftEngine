package fr.openmc.riftengine.core.managers.skull;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import fr.openmc.riftengine.core.RiftPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.geysermc.geyser.api.GeyserApi;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

public final class SkullPacketListener extends PacketAdapter {
    private final SkullGlyphManager manager;

    public SkullPacketListener(RiftPlugin plugin, SkullGlyphManager manager) {
        super(plugin,
                PacketType.Play.Server.SYSTEM_CHAT,
                PacketType.Play.Server.SET_ACTION_BAR_TEXT,
                PacketType.Play.Server.SET_TITLE_TEXT,
                PacketType.Play.Server.SET_SUBTITLE_TEXT);
        this.manager = manager;
    }

    @Override
    public void onPacketSending(PacketEvent event) {
        if (!GeyserApi.api().isBedrockPlayer(event.getPlayer().getUniqueId())) return;

        WrappedChatComponent wrapped = event.getPacket().getChatComponents().readSafely(0);
        if (wrapped == null) return;

        JsonElement json = JsonParser.parseString(wrapped.getJson());
        removeClicks(json);

        Component original = GsonComponentSerializer.gson().deserializeFromTree(json);
        Component replaced = replace(original);
        if (replaced.equals(original)) return;

        PacketContainer packet = event.getPacket().shallowClone();
        packet.getChatComponents().write(0, WrappedChatComponent.fromJson(
                GsonComponentSerializer.gson().serialize(replaced)));
        event.setPacket(packet);
    }

    private void removeClicks(JsonElement element) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(this::removeClicks);
        } else if (element.isJsonObject()) {
            element.getAsJsonObject().remove("click_event");
            element.getAsJsonObject().asMap().values().forEach(this::removeClicks);
        }
    }

    private Component replace(Component component) {
        List<Component> children = component.children().stream().map(this::replace).toList();

        if (component instanceof ObjectComponent object
                && object.contents() instanceof PlayerHeadObjectContents head) {
            return Component.text().style(object.style())
                    .append(Component.text(manager.glyphFor(skinUrl(head)), NamedTextColor.WHITE))
                    .append(children)
                    .build();
        }

        if (component instanceof TranslatableComponent translatable) {
            component = translatable.arguments(translatable.arguments().stream()
                    .map(argument -> replace(argument.asComponent()))
                    .toList());
        }
        return component.children(children);
    }

    private String skinUrl(PlayerHeadObjectContents head) {
        for (PlayerHeadObjectContents.ProfileProperty property : head.profileProperties()) {
            if (!property.name().equals("textures")) continue;

            String decoded = new String(Base64.getDecoder().decode(property.value()), StandardCharsets.UTF_8);
            var textures = JsonParser.parseString(decoded).getAsJsonObject().getAsJsonObject("textures");
            if (textures.has("SKIN")) {
                return textures.getAsJsonObject("SKIN").get("url").getAsString();
            }
        }

        UUID uuid = head.id();
        if (uuid == null && head.name() != null) {
            OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(head.name());
            if (player != null) uuid = player.getUniqueId();
        }
        return uuid == null ? null : manager.getSkinUrl(uuid);
    }
}