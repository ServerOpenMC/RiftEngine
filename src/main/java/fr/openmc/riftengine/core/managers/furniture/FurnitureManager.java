
package fr.openmc.riftengine.core.managers.furniture;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.managers.converter.ConverterManager;
import io.papermc.paper.event.player.PlayerTrackEntityEvent;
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
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.geysermc.geyser.api.GeyserApi;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FurnitureManager implements Listener {
    private static final NamespacedKey IA_FACE =
            new NamespacedKey("itemsadder", "placement_face");

    private static final Set<String> WALL_FACES =
            Set.of("NORTH", "SOUTH", "EAST", "WEST");

    private static final NamespacedKey IA_FURNITURE =
            new NamespacedKey("itemsadder", "placeable_entity_item");

    private static final NamespacedKey FURNITURE_KEY =
            new NamespacedKey("riftengine", "furniture");

    private final Set<String> furnituresId;

    private final Map<UUID, UUID> standByDisplay = new ConcurrentHashMap<>();
    private final Map<UUID, String> furnitureByStand = new ConcurrentHashMap<>();

    public FurnitureManager(ConverterManager converterManager) {
        this.furnituresId = new HashSet<>();

        for (FurnitureEntry furnitureEntry : converterManager.getFurnitures().values()) {
            furnituresId.add(furnitureEntry.namespacedId());
        }

        start();
    }

    public void start() {
        RiftPlugin.getInstance().registerListener(this);

        for (World world : Bukkit.getWorlds()) {
            for (ItemDisplay display : world.getEntitiesByClass(ItemDisplay.class)) {
                createFurniture(display);
            }
        }
    }

    public void stop() {
        for (UUID furnitureUUID : Set.copyOf(furnitureByStand.keySet())) {
            removeFurniture(furnitureUUID);
        }

        standByDisplay.clear();
        furnitureByStand.clear();
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();

        if (entity instanceof ItemDisplay display) {
            Bukkit.getScheduler().runTask(
                    RiftPlugin.getInstance(),
                    () -> createFurniture(display)
            );
        } else if (entity instanceof ArmorStand stand
                && stand.getPersistentDataContainer().has(
                FURNITURE_KEY,
                PersistentDataType.STRING
        )
                && !furnitureByStand.containsKey(stand.getUniqueId())) {
            stand.remove();
        }
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        if (!(event.getEntity() instanceof ItemDisplay display)) return;

        UUID standUUID = standByDisplay.remove(display.getUniqueId());

        if (standUUID != null) {
            removeFurniture(standUUID);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (!GeyserApi.api().isBedrockPlayer(player.getUniqueId())) return;

        for (UUID furnitureUUID : furnitureByStand.keySet()) {
            Entity entity = Bukkit.getEntity(furnitureUUID);

            if (entity != null) {
                player.showEntity(RiftPlugin.getInstance(), entity);
            }
        }
    }

    @EventHandler
    public void onTrack(PlayerTrackEntityEvent event) {
        Player player = event.getPlayer();
        if (!(event.getEntity() instanceof ArmorStand stand)
                || !GeyserApi.api().isBedrockPlayer(player.getUniqueId())) return;

        Bukkit.getScheduler().runTaskLater(RiftPlugin.getInstance(), () -> {
            String id = stand.getPersistentDataContainer().get(IA_FURNITURE, PersistentDataType.STRING);
            if (!stand.isValid() || !player.isOnline()
                    || id == null || !furnituresId.contains(id)) return;

            ItemStack helmet = stand.getEquipment().getHelmet();
            if (helmet == null || helmet.isEmpty()) return;

            ItemStack fake = helmet.clone();
            fake.editMeta(meta -> meta.setItemModel(new NamespacedKey(
                    "riftengine", "furniture_floor/" + id.replace(':', '/'))));
            player.sendEquipmentChange(stand, EquipmentSlot.HEAD, fake);
        }, 2L);
    }

    private void createFurniture(ItemDisplay display) {
        if (!display.isValid()
                || standByDisplay.containsKey(display.getUniqueId()))
            return;

        String furnitureId = display.getPersistentDataContainer().get(
                IA_FURNITURE,
                PersistentDataType.STRING
        );

        if (furnitureId == null || !furnituresId.contains(furnitureId)) return;

        Location location = display.getLocation();
        ItemStack helmet = display.getItemStack().clone();
        String face = display.getPersistentDataContainer().get(IA_FACE, PersistentDataType.STRING);

        String variant = face != null && WALL_FACES.contains(face) ? "wall" : "floor";
        String path = "furniture_" + variant + "/" + furnitureId.replace(':', '/');
        helmet.editMeta(meta -> meta.setItemModel(new NamespacedKey("riftengine", path)));

        ArmorStand finalStand = location.getWorld().spawn(
                location,
                ArmorStand.class,
                stand -> {
                    stand.setVisibleByDefault(false);
                    stand.setInvisible(true);
                    stand.setMarker(true);
                    stand.setGravity(false);
                    stand.setSilent(true);
                    stand.setInvulnerable(true);
                    stand.setPersistent(false);

                    stand.getPersistentDataContainer().set(FURNITURE_KEY, PersistentDataType.STRING, furnitureId);

                    EntityEquipment equipment = stand.getEquipment();
                    if (equipment != null) {
                        equipment.setHelmet(helmet);
                    }

                    furnitureByStand.put(stand.getUniqueId(), furnitureId);
                }
        );

        finalStand.setRotation(
                location.getYaw(),
                location.getPitch()
        );

        standByDisplay.put(display.getUniqueId(), finalStand.getUniqueId());

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (GeyserApi.api().isBedrockPlayer(player.getUniqueId())) {
                player.showEntity(RiftPlugin.getInstance(), finalStand);
            }
        }
    }

    private void removeFurniture(UUID furnitureUUID) {
        furnitureByStand.remove(furnitureUUID);

        Entity entity = Bukkit.getEntity(furnitureUUID);

        if (entity != null) {
            entity.remove();
        }
    }
}
