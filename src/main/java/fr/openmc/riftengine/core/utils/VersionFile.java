package fr.openmc.riftengine.core.utils;

import lombok.Getter;

public enum VersionFile {
    ATTACHABLE("1.10.0"),
    ANIMATION("1.10.0"),
    GEOMETRY("1.16.0"),
    RENDER_CONTROLLER("1.10.0"),
    SOUND_DEFINITION("1.20.20"),

    BLOCK_MAPPING("1"),
    ITEM_MAPPING("2"),
    SKULL_MAPPING("1")

    ;

    @Getter
    private final String version;

    VersionFile(String version) {
        this.version = version;
    }
}
