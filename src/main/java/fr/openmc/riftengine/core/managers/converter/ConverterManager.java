package fr.openmc.riftengine.core.managers.converter;

import com.comphenix.protocol.ProtocolLibrary;
import fr.openmc.core.OMCRegistry;
import fr.openmc.core.bootstrap.integration.OMCLogger;
import fr.openmc.core.utils.ZipUtils;
import fr.openmc.core.utils.file.FilesUtils;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureEntry;
import fr.openmc.riftengine.api.scanner.furniture.FurnitureScanner;
import fr.openmc.riftengine.api.scanner.items.ItemEntry;
import fr.openmc.riftengine.core.RiftConfig;
import fr.openmc.riftengine.core.RiftPlugin;
import fr.openmc.riftengine.core.RiftRegistry;
import fr.openmc.riftengine.core.listeners.ChestGuiTitleListener;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.managers.converter.writers.blocks.BlocksMappingWriter;
import fr.openmc.riftengine.core.managers.converter.writers.blocks.TerrainTextureJsonWriter;
import fr.openmc.riftengine.core.managers.converter.writers.blocks.model.BlockModelAnimationWriter;
import fr.openmc.riftengine.core.managers.converter.writers.blocks.model.BlockModelAttachableWriter;
import fr.openmc.riftengine.core.managers.converter.writers.blocks.model.BlockModelGeometryWriter;
import fr.openmc.riftengine.core.managers.converter.writers.blocks.model.TerrainTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.furniture.FurnitureAnimationWriter;
import fr.openmc.riftengine.core.managers.converter.writers.furniture.FurnitureAttachableWriter;
import fr.openmc.riftengine.core.managers.converter.writers.furniture.FurnitureGeometryWriter;
import fr.openmc.riftengine.core.managers.converter.writers.furniture.FurnitureTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.chestgui.ChestGuiTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.chestgui.ChestScreenWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.font.FontWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.icons.IconsWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.icons.SymbolWriter;
import fr.openmc.riftengine.core.managers.converter.writers.glyph.skull.SkullGlyphWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.ItemsMappingWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.ItemsTextureJsonWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.ItemsTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.specials.armor.CustomArmorAttachableWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.specials.armor.CustomArmorTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.specials.model.ItemModelAnimationWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.specials.model.ItemModelAttachableWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.specials.model.ItemModelGeometryWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.specials.model.ItemModelTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.items.specials.skulls.SkullMappingWriter;
import fr.openmc.riftengine.core.managers.converter.writers.manifest.IconWriter;
import fr.openmc.riftengine.core.managers.converter.writers.manifest.ManifestWriter;
import fr.openmc.riftengine.core.managers.converter.writers.manifest.PackIdentity;
import fr.openmc.riftengine.core.managers.converter.writers.sounds.SoundsDefinitionsJsonWriter;
import fr.openmc.riftengine.core.managers.converter.writers.sounds.SoundsFileWriter;
import fr.openmc.riftengine.core.managers.converter.writers.textures.Model2dTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.tooltip.UiCommonTooltipWriter;
import fr.openmc.riftengine.core.managers.converter.writers.tooltip.glyph.TooltipGlyphApplicatorWriter;
import fr.openmc.riftengine.core.managers.converter.writers.tooltip.glyph.TooltipGlyphAssignatorWriter;
import fr.openmc.riftengine.core.managers.converter.writers.tooltip.textures.TooltipTextureWriter;
import fr.openmc.riftengine.core.managers.converter.writers.translations.TranslationInjector;
import fr.openmc.riftengine.core.managers.converter.writers.ui.ScoreboardUiWriter;
import fr.openmc.riftengine.core.resolvers.block.BlockGeometryResolver;
import fr.openmc.riftengine.core.resolvers.items.ItemResourceResolver;
import fr.openmc.riftengine.core.resolvers.mcmeta.animation.AnimationMcMetaResolver;
import fr.openmc.riftengine.core.resolvers.mcmeta.gui.GuiMcMetaResolver;
import fr.openmc.riftengine.core.resolvers.tooltip.TooltipResourceResolver;
import fr.openmc.riftengine.core.utils.AssetRender;
import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ConverterManager {
    private final AssetRender assetRender;

    private final Path outputDir;
    @Getter
    private final Path bedrockRpDir;
    @Getter
    private final Path javaRpDir;

    @Getter
    private final Map<String, FurnitureEntry> furnitures;

    private final List<PackWriter> writers = new ArrayList<>();

    public ConverterManager(RiftPlugin plugin) throws IOException {
        RiftConfig config = plugin.getRiftConfig();
        Path itemsAdderContents = getItemsAdderContents(plugin);

        Path javaPackPath = getJavaPackPath(RiftPlugin.getInstance());

        // Extraction des resourcepacks
        this.outputDir = plugin.getOutputDir();

        FilesUtils.deleteDirectory(outputDir.toFile());
        Files.createDirectories(outputDir);

        this.javaRpDir = outputDir.resolve("java");
        this.bedrockRpDir = outputDir.resolve("bedrock");
        Files.createDirectories(this.bedrockRpDir);

        ZipUtils.unzip(javaPackPath, this.javaRpDir);

        // Init divers
        this.assetRender = new AssetRender(javaPackPath.toFile(), outputDir);

        ProtocolLibrary.getProtocolManager().addPacketListener(
                new ChestGuiTitleListener(this.javaRpDir,
                        getItemsAdderContents(RiftPlugin.getInstance()).getParent(),
                        RiftPlugin.getInstance()));

        // Chargement des writers
        try {
            PackIdentity identity = PackIdentity.loadOrCreate(plugin);
            List<ItemEntry> items = OMCRegistry.SCANNERS.ITEMS.scan(itemsAdderContents);
            this.furnitures = OMCRegistry.SCANNERS.FURNITURE.getCache(
                    new FurnitureScanner.Input(items, javaRpDir));

            ItemResourceResolver itemResolver = RiftRegistry.RESOLVERS.ITEM_RESOURCE_RESOLVER;
            BlockGeometryResolver blockGeometryResolver = RiftRegistry.RESOLVERS.BLOCK_GEOMETRY_RESOLVER;
            TooltipResourceResolver tooltipResolver = RiftRegistry.RESOLVERS.TOOLTIP_RESOURCE_RESOLVER;
            GuiMcMetaResolver guiResolver = RiftRegistry.RESOLVERS.GUI_MCMETA_RESOLVER;
            AnimationMcMetaResolver animResolver = RiftRegistry.RESOLVERS.ANIMATION_MCMETA_RESOLVER;

            register("Textures des tooltips", new TooltipTextureWriter(items, guiResolver, tooltipResolver));
            register("Assignations des glyphs pour les tooltips",
                    new TooltipGlyphAssignatorWriter(items, tooltipResolver));
            register("Application des glyphs sur les items",
                    new TooltipGlyphApplicatorWriter(items, itemsAdderContents));
            register("Génération du JSON UI pour les tooltips",
                    new UiCommonTooltipWriter(items, tooltipResolver, guiResolver, animResolver));

            register("Icônes", new IconWriter());
            register("Manifest", new ManifestWriter(identity));
            register("Traductions", new TranslationInjector());
            register("Polices", new FontWriter());

            register("Scoreboard",
                    new ScoreboardUiWriter(config.isHideScoreboardNumberBedrock()));

            register("Sounds Definitions Json", new SoundsDefinitionsJsonWriter());
            register("Sounds File", new SoundsFileWriter());

            register("Icônes ItemsAdder", new IconsWriter(itemsAdderContents));
            register("Mappings des symboles", new SymbolWriter());

            register("Textures des Chest GUI", new ChestGuiTextureWriter());
            register("Génération du JSON UI pour les Chest GUI", new ChestScreenWriter());

            register("Textures des items", new ItemsTextureJsonWriter(items, itemResolver));
            register("Fichiers de textures des items", new ItemsTextureWriter(items, itemResolver));
            register("Mappings des items", new ItemsMappingWriter(items, itemResolver, furnitures));

            register("Mappings des têtes", new SkullMappingWriter(items));
            register("Génération des glyphs de têtes", new SkullGlyphWriter(assetRender));

            register("Textures des armures", new CustomArmorTextureWriter(items));
            register("Génération des attachables pour les armures", new CustomArmorAttachableWriter(items, itemResolver));

            register("Générations des textures 2d pour les modèles", new Model2dTextureWriter(items, itemResolver));

            register("Textures des items 3d", new ItemModelTextureWriter(items));
            register("Génération des fichiers de géometrie", new ItemModelGeometryWriter(items));
            register("Générations des attachables pour les items 3D", new ItemModelAttachableWriter(items, itemResolver));
            register("Générations des animations pour les items 3D", new ItemModelAnimationWriter(items));

            register("Textures des blocs", new TerrainTextureWriter(items, itemResolver));
            register("Fichiers de textures des blocs",
                    new TerrainTextureJsonWriter(identity, items, itemResolver));
            register("Mappings des blocs", new BlocksMappingWriter(items, itemResolver, blockGeometryResolver));

            register("Générations des géometries pour les blocks 3D", new BlockModelGeometryWriter(items, itemResolver));
            register("Générations des attachable pour les blocks 3D", new BlockModelAttachableWriter(items));
            register("Générations des animations pour les blocks 3D", new BlockModelAnimationWriter(items));

            register("Génération des textures pour les furnitures", new FurnitureTextureWriter(furnitures));
            register("Génération des géométries pour les furnitures", new FurnitureGeometryWriter(furnitures));
            register("Génération des animations pour les furnitures", new FurnitureAnimationWriter(furnitures));
            register("Génération des attachables pour les furnitures", new FurnitureAttachableWriter(furnitures, itemResolver));

        } catch (Exception e) {
            throw new RuntimeException("Erreur lors d'initialisation du ConverterManager", e);
        }
    }

    private void register(String name, PackWriter writer) {
        writers.add(new RegisteredPackWriter(name, writer));
    }

    /**
     * Prends un pack java et le convertit en pack bedrock
     */
    public Path generateConvertedPack() throws Exception {
        for (PackWriter writer : writers) {
            writer.linkAssetRender(this.assetRender);

            writer.write(this.bedrockRpDir, this.javaRpDir);
        }

        RiftRegistry.GLYPHS.writePages(this.bedrockRpDir);

        Path outputPack = outputDir.resolve("bedrock_pack.mcpack");
        Files.deleteIfExists(outputPack);
        ZipUtils.zip(this.bedrockRpDir, outputPack);

        OMCLogger.successFormatted("Pack bedrock généré : " + outputPack);
        return outputPack;
    }

    public static Path getJavaPackPath(JavaPlugin plugin) {
        File pluginsDir = plugin.getDataFolder().getParentFile(); // * root/plugins/
        File itemsAdderDir = new File(pluginsDir, "ItemsAdder"); // * root/plugins/ItemsAdder
        File outputDir = new File(itemsAdderDir, "output"); // * root/plugins/ItemsAdder/output
        File clientPacksDir = new File(outputDir, "client_packs"); // * root/plugins/ItemsAdder/output/client_packs/

        return FilesUtils.listFileNames(clientPacksDir.toPath().toAbsolutePath().toString()).stream()
                .filter(name -> name.contains(".zip") && name.contains("26_3") && name.contains("fast_compression"))
                .findFirst()
                .map(name -> clientPacksDir.toPath().resolve(name))
                .orElse(null);
    }

    public static Path getItemsAdderContents(JavaPlugin plugin) {
        File pluginsDir = plugin.getDataFolder().getParentFile(); // * root/plugins/
        File itemsAdderDir = new File(pluginsDir, "ItemsAdder"); // * root/plugins/ItemsAdder
        File contentDir = new File(itemsAdderDir, "contents"); // * root/plugins/ItemsAdder/output

        return contentDir.toPath();
    }
}
