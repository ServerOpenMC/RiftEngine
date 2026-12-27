package fr.openmc.riftengine.core.managers.converter.writers.sounds;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import fr.openmc.core.OMCRegistry;
import fr.openmc.riftengine.api.scanner.sounds.SoundEntry;
import fr.openmc.riftengine.core.managers.converter.writers.PackWriter;
import fr.openmc.riftengine.core.utils.VersionFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Ecrit le sounds_definitions.json sert a register les sons custom
 */
public class SoundsDefinitionsJsonWriter extends PackWriter {
    private static final String OUTPUT_FILE = "sounds/sound_definitions.json";

    @Override
    public void write(Path bedrockRootPath, Path javaRootPath) throws IOException {
        List<SoundEntry> sounds = OMCRegistry.SCANNERS.SOUNDS.scan(javaRootPath);
        JsonObject definitions = new JsonObject();

        for (SoundEntry entry : sounds) {
            JsonArray array = new JsonArray();
            for (String resourceId : entry.soundResourcesId()) {
                if (resourceId == null) continue;
                array.add(entry.toBedrockPath("minecraft", resourceId));
            }
            if (array.isEmpty()) continue;

            JsonObject def = new JsonObject();
            def.addProperty("category", "player");
            def.add("sounds", array);
            definitions.add(entry.toBedrockEventId(), def);
        }

        JsonObject root = new JsonObject();
        root.addProperty("format_version", VersionFile.SOUND_DEFINITION.getVersion());
        root.add("sound_definitions", definitions);

        Path outputFile = bedrockRootPath.resolve(OUTPUT_FILE);
        this.writeJsonFile(outputFile, root);
    }
}
