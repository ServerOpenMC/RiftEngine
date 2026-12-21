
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
import org.bukkit.block.BlockFace;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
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
            for (Entity entity : world.getEntities()) {
                createFurniture(entity);
            }
        }
    }

    public void stop() {
        // Réaffiche les cadres cachés
        for (UUID sourceUUID : standByDisplay.keySet()) {
            if (Bukkit.getEntity(sourceUUID) instanceof ItemFrame frame) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.showEntity(RiftPlugin.getInstance(), frame);
                }
            }
        }

        for (UUID standUUID : Set.copyOf(furnitureByStand.keySet())) {
            removeFurniture(standUUID);
        }

        standByDisplay.clear();
        furnitureByStand.clear();
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();

        if (entity instanceof ItemDisplay || entity instanceof ItemFrame) {
            Bukkit.getScheduler().runTask(
                    RiftPlugin.getInstance(), () -> createFurniture(entity));
        } else if (entity instanceof ArmorStand stand
                && stand.getPersistentDataContainer().has(FURNITURE_KEY, PersistentDataType.STRING)
                && !furnitureByStand.containsKey(stand.getUniqueId())) {
            stand.remove();
        }
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent event) {
        UUID standUUID = standByDisplay.remove(event.getEntity().getUniqueId());
        if (standUUID != null) removeFurniture(standUUID);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!GeyserApi.api().isBedrockPlayer(player.getUniqueId())) return;

        standByDisplay.forEach((sourceUUID, standUUID) -> {
            Entity stand = Bukkit.getEntity(standUUID);
            if (stand != null) player.showEntity(RiftPlugin.getInstance(), stand);

            if (Bukkit.getEntity(sourceUUID) instanceof ItemFrame frame) {
                player.hideEntity(RiftPlugin.getInstance(), frame);
            }
        });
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

    private void createFurniture(Entity source) {
        if (!source.isValid() || standByDisplay.containsKey(source.getUniqueId())) return;

        String furnitureId = source.getPersistentDataContainer()
                .get(IA_FURNITURE, PersistentDataType.STRING);
        if (furnitureId == null || !furnituresId.contains(furnitureId)) return;

        Location location = source.getLocation();
        ItemStack helmet;
        String variant = "floor";

        if (source instanceof ItemDisplay display) {
            helmet = display.getItemStack().clone();
            String face = source.getPersistentDataContainer()
                    .get(IA_FACE, PersistentDataType.STRING);
            if (face != null && WALL_FACES.contains(face)) variant = "wall";
        } else if (source instanceof ItemFrame frame && frame.getFacing() == BlockFace.UP) {
            helmet = frame.getItem().clone();
            location.setY(location.getBlockY());
            location.setYaw(frame.getRotation().ordinal() * 45f);
            location.setPitch(0);
        } else {
            return;
        }

        if (helmet.isEmpty()) return;

        String path = "furniture_" + variant + "/" + furnitureId.replace(':', '/');
        helmet.editMeta(meta -> meta.setItemModel(new NamespacedKey("riftengine", path)));

        ArmorStand created = location.getWorld().spawn(location, ArmorStand.class, stand -> {
            stand.setVisibleByDefault(false);
            stand.setInvisible(true);
            stand.setMarker(true);
            stand.setGravity(false);
            stand.setSilent(true);
            stand.setInvulnerable(true);
            stand.setPersistent(false);
            stand.getPersistentDataContainer()
                    .set(FURNITURE_KEY, PersistentDataType.STRING, furnitureId);
            stand.getEquipment().setHelmet(helmet);
            furnitureByStand.put(stand.getUniqueId(), furnitureId);
        });

        created.setRotation(location.getYaw(), location.getPitch());
        standByDisplay.put(source.getUniqueId(), created.getUniqueId());

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!GeyserApi.api().isBedrockPlayer(player.getUniqueId())) continue;

            player.showEntity(RiftPlugin.getInstance(), created);
            if (source instanceof ItemFrame frame) {
                player.hideEntity(RiftPlugin.getInstance(), frame);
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
