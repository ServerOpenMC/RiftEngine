package fr.openmc.riftengine.core;

import fr.openmc.core.bootstrap.integration.OMCLogger;

public enum RiftLog {
    RIFT_DISABLE("RiftEngine désactivé", LogType.INFO),
    RIFT_PACK_INFO("Pack chargé avec succès (pack={})", LogType.INFO),
    REGISTRY_LOADED("Registre {} chargé pendant le runtime", LogType.SUCCESS),
    REGISTRY_DISABLE("Registre {} stoppé", LogType.SUCCESS),

    IMAGE_NOT_FOUND("Image introuvable pour {} dans le path {} (skip)", LogType.ERROR),
    ERROR_READING("Erreur de lecture pour {} (skip) : ", LogType.ERROR),
    ICON_TYPE_NOT_RECOGNIZED("Icon type {} : n'est pas reconnu", LogType.ERROR),
    ICON_SKIPPED("Image manquante pour {} emoji(s)/icon(s) sur {}.", LogType.INFO),
    DETECTED_AS("{} ({}x{}) détecté comme {}", LogType.INFO),
    SYMBOL_KEY_NOT_FOUND("Clé {} introuvable dans {}.", LogType.WARN),
    NUMBER_GLYPH_REGISTERED("{}/{} glyphs enregistré", LogType.INFO),

    ITEM_NOT_RESOURCE("Item {} : n'a pas de best resources", LogType.WARN),
    RESOURCE_NOT_FOUND("Item {} : a aucune resource", LogType.WARN),
    NUMBER_TOOLTIP_REGISTERED("{}/{} tooltip enregistré", LogType.INFO),
    GLYPH_NOT_FOUND("Glyph {} introuvable", LogType.WARN),
    FLIPBOOK_NULL("Flipbook est null pour ce tooltip {}", LogType.WARN),
    NULL("{} est null", LogType.WARN),
    ENTRY_EQUIPMENT_NULL("{} est null, item qui se fait passer pour une piece d'armure mais que la texture/model est géré autrement ", LogType.WARN),

    MODEL_PARENT("le model ({}) convertit est null, le model hérite surement de parent et doit etre géré autrement", LogType.WARN),
    MODEL_NULL("la texture 2d de {}, ne peut pas etre crée car son model est null", LogType.WARN),

    FURNITURE_TEXTURE_NOT_RESOLVED("la texture pour la furniture {} ne peut pas etre résolue", LogType.WARN),
    FURNITURE_GEO_CONVERT("Convertion en .geo la furniture {} ne peut pas etre execute", LogType.WARN),

    PATH_CANT_REDUCED_TO_TEXTURES("resource {} ne peut pas etre réduite à un chemin de texture", LogType.WARN),

    SKULL_ERROR("Une erreur est survenue lors de la conversion du skull {}", LogType.WARN),
    SKULL_GENERATED("{} Custom Skull enregistré", LogType.SUCCESS),
    SKULL_PATH_NOT_FOUND("Le chemin des tetes en base 64 {} n'existe pas", LogType.WARN),
    SKIN_NOT_SAVED("Un skin n'a pas pu être sauvegardé {}", LogType.WARN),
    SKULL_GLYPH_SKIP("Glyph de tete {} ignorée {}", LogType.WARN)
    ;

    public static void logBanner(String pluginVersion, String server, String javaVersion) {
        OMCLogger.info("\u001B[1;35m██████╗ ██╗███████╗████████╗    \u001B[0;95mRiftEngine v{}\u001B[0m", pluginVersion);
        OMCLogger.info("\u001B[1;35m██╔══██╗██║██╔════╝╚══██╔══╝    \u001B[0;90mPaper {}\u001B[0m", server);
        OMCLogger.info("\u001B[1;95m██████╔╝██║█████╗     ██║       \u001B[0;90mJava  {}\u001B[0m", javaVersion);
        OMCLogger.info("\u001B[1;95m██╔══██╗██║██╔══╝     ██║   \u001B[0m");
        OMCLogger.info("\u001B[1;35m██║  ██║██║██║        ██║   \u001B[0m");
        OMCLogger.info("\u001B[1;95m╚═╝  ╚═╝╚═╝╚═╝        ╚═╝   \u001B[0m");
        OMCLogger.info("");
    }

    private enum LogType {
        WARN,
        ERROR,
        DEBUG,
        INFO,
        SUCCESS
    }

    private final String message;
    private final LogType type;

    RiftLog(String message, LogType type) {
        this.message = message;
        this.type = type;
    }

    public void send(Object... args) {
        if (type == LogType.WARN) {
            OMCLogger.warnFormatted(message, args);
        } else if (type == LogType.ERROR) {
            OMCLogger.errorFormatted(message, args);
        } else if (type == LogType.DEBUG) {
            OMCLogger.debug(message, args);
        } else if (type == LogType.INFO) {
            OMCLogger.infoFormatted(message, args);
        } else if (type == LogType.SUCCESS) {
            OMCLogger.successFormatted(message, args);
        }
    }
}
