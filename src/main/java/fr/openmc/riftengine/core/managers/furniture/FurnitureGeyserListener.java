package fr.openmc.riftengine.core.managers.furniture;

import fr.openmc.core.bootstrap.integration.OMCLogger;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.core.RiftPlugin;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.entity.custom.CustomEntityDefinition;
import org.geysermc.geyser.api.event.java.ServerSpawnEntityEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineEntitiesEvent;
import org.geysermc.geyser.api.util.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings("UnstableApiUsage")
public final class FurnitureGeyserListener {
    private final FurnitureManager furnitureManager;
    private final Map<String, FurnitureEntry> furnitures;
    private final Map<String, CustomEntityDefinition> definitions = new ConcurrentHashMap<>();

    public FurnitureGeyserListener(Map<String, FurnitureEntry> furnitures, FurnitureManager furnitureManager) {
        RiftPlugin plugin = RiftPlugin.getInstance();

        this.furnitures = furnitures;
        this.furnitureManager = furnitureManager;

        GeyserApi.api().eventBus().subscribe(plugin, GeyserDefineEntitiesEvent.class, this::onDefineEntities);
        GeyserApi.api().eventBus().subscribe(plugin, ServerSpawnEntityEvent.class, this::onSpawnEntity);
    }

    private void onDefineEntities(GeyserDefineEntitiesEvent event) {
        definitions.clear();
        furnitures.forEach((id, furniture) -> {
            CustomEntityDefinition definition = CustomEntityDefinition.of(Identifier.of(furniture.entityId()));
            event.register(definition);
            definitions.put(id, definition);
        });
        OMCLogger.infoFormatted(definitions.size() + " furniture enregistrés.");
    }

    private void onSpawnEntity(ServerSpawnEntityEvent event) {
        String furnitureId = furnitureManager.furnitureOf(event.uuid());
        if (furnitureId == null) return;

        CustomEntityDefinition definition = definitions.get(furnitureId);
        System.out.println("defi " + definition);
        if (definition != null) event.definition(definition);
    }
}