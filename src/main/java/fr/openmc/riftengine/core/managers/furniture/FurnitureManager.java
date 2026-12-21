package fr.openmc.riftengine.core.managers.furniture;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.managers.converter.ConverterManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.geysermc.geyser.api.GeyserApi;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestion des Furnitures via des armors stands
 */
public final class FurnitureManager implements Listener {
    private static final NamespacedKey IA_FURNITURE = new NamespacedKey("itemsadder", "placeable_entity_item");
    private static final NamespacedKey FURNITURE_KEY = new NamespacedKey("riftengine", "furniture");

    private final Set<String> furnituresId;

    private final Map<UUID, UUID> standByDisplay = new ConcurrentHashMap<>();
    private final Map<UUID, String> furnitureByStand = new ConcurrentHashMap<>();

    public FurnitureManager(ConverterManager converterManager) {
        this.furnituresId = new HashSet<>();

        for (FurnitureEntry furnitureEntry : converterManager.getFurnitures().values())
            furnituresId.add(furnitureEntry.namespacedId());

        start();
        RiftPlugin.getInstance().registerListener(this);
        new FurnitureGeyserListener(converterManager.getFurnitures(), this);
    }

    public String furnitureOf(UUID furnitureUUID) {
        return furnitureByStand.get(furnitureUUID);
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, RiftPlugin.getInstance());
        for (World world : Bukkit.getWorlds())
            for (ItemDisplay display : world.getEntitiesByClass(ItemDisplay.class))
                createFurniture(display);
    }

    public void stop() {
        for (UUID furnitureUUID : Set.copyOf(furnitureByStand.keySet()))
            removeFurniture(furnitureUUID);
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof ItemDisplay display) {
            Bukkit.getScheduler().runTask(RiftPlugin.getInstance(), () -> createFurniture(display));
        } else if (entity instanceof ArmorStand stand
                && stand.getPersistentDataContainer().has(FURNITURE_KEY, PersistentDataType.STRING)
                && !furnitureByStand.containsKey(stand.getUniqueId())) {
            stand.remove();
        }
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        if (!(event.getEntity() instanceof ItemDisplay display)) return;
        UUID stand = standByDisplay.remove(display.getUniqueId());
        if (stand != null) removeFurniture(stand);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!GeyserApi.api().isBedrockPlayer(player.getUniqueId())) return;
        for (UUID furnitureUUID : furnitureByStand.keySet()) {
            Entity entity = Bukkit.getEntity(furnitureUUID);
            if (entity != null) player.showEntity(RiftPlugin.getInstance(), entity);
        }
    }

    private void createFurniture(ItemDisplay display) {
        if (!display.isValid() || standByDisplay.containsKey(display.getUniqueId())) return;

        String furnitureId = display.getPersistentDataContainer().get(IA_FURNITURE, PersistentDataType.STRING);
        if (furnitureId == null || !furnituresId.contains(furnitureId)) return;

        Location location = display.getLocation();
        ArmorStand finalStand = location.getWorld().spawn(location, ArmorStand.class, stand -> {
            stand.setVisibleByDefault(false);
            stand.setInvisible(false);
            stand.setMarker(true);
            stand.setGravity(false);
            stand.setSilent(true);
            stand.setInvulnerable(true);
            stand.setPersistent(false);

            stand.getPersistentDataContainer().set(FURNITURE_KEY, PersistentDataType.STRING, furnitureId);

            furnitureByStand.put(stand.getUniqueId(), furnitureId);
        });
        standByDisplay.put(display.getUniqueId(), finalStand.getUniqueId());

        for (Player player : Bukkit.getOnlinePlayers())
            if (GeyserApi.api().isBedrockPlayer(player.getUniqueId()))  {
                player.showEntity(RiftPlugin.getInstance(), finalStand);
            }
    }

    private void removeFurniture(UUID furnitureUUID) {
        furnitureByStand.remove(furnitureUUID);
        Entity entity = Bukkit.getEntity(furnitureUUID);
        if (entity != null) entity.remove();
    }
}