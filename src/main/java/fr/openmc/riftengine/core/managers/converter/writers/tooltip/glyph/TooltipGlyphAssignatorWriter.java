package fr.openmc.riftengine.core.managers.converter.writers.tooltip.glyph;

import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.core.RiftLog;
import fr.openmc.riftengine.core.RiftRegistry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.registry.glyphs.GlyphsRegistry;
import fr.openmc.riftengine.core.registry.glyphs.types.TooltipGlyph;
import fr.openmc.riftengine.core.resolvers.tooltip.ResolvedTooltipResource;
import fr.openmc.riftengine.core.resolvers.tooltip.TooltipResourceResolver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class TooltipGlyphAssignatorWriter extends PackWriter {
    private final List<ItemEntry> items;
    private final TooltipResourceResolver resolver;

    public TooltipGlyphAssignatorWriter(List<ItemEntry> items, TooltipResourceResolver resolver) {
        this.items = items;
        this.resolver = resolver;
    }

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws IOException {
        // todo: faire un TooltipScanner quand OpenMC sera divisé en module
        Map<String, ResolvedTooltipResource> tooltipResources = new TreeMap<>();
        for (ItemEntry itemEntry : items) {
            ResolvedTooltipResource resource = resolver.resolve(javaRootPath, itemEntry);
            if (resource == null) continue;

            tooltipResources.put(resource.resourceId(), resource);
        }

        for (ResolvedTooltipResource resource : tooltipResources.values()) {
            RiftRegistry.GLYPHS.allocate(resource.resourceId(),
                    (id, page, row, col) -> new TooltipGlyph(id, page, row, col, resource));
        }

        RiftLog.NUMBER_GLYPH_REGISTERED.send(tooltipResources.size(), GlyphsRegistry.MAX_PER_PAGE);
    }
}