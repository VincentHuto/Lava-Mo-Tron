package com.vincenthuto.lavamotron.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class LavamotronResourceSchemaTest {
    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void usesSingular121DataDirectories() {
        assertTrue(Files.isDirectory(RESOURCES.resolve("data/lavamotron/recipe")));
        assertTrue(Files.isDirectory(RESOURCES.resolve("data/lavamotron/loot_table")));
        assertTrue(Files.isDirectory(RESOURCES.resolve("data/minecraft/tags/block")));
        assertFalse(Files.exists(RESOURCES.resolve("data/lavamotron/recipes")));
        assertFalse(Files.exists(RESOURCES.resolve("data/lavamotron/loot_tables")));
        assertFalse(Files.exists(RESOURCES.resolve("data/minecraft/tags/blocks")));
    }

    @Test
    void recipeResultsUse121ItemStackObjects() throws IOException {
        Path recipeRoot = RESOURCES.resolve("data/lavamotron/recipe");
        try (Stream<Path> paths = Files.walk(recipeRoot)) {
            for (Path recipe : paths.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(recipe)).getAsJsonObject();
                JsonElement result = json.get("result");
                assertTrue(
                        result != null && result.isJsonObject(),
                        () -> recipe + " must use an object result");
                assertTrue(
                        result.getAsJsonObject().has("id"),
                        () -> recipe + " result must use the 1.21 id field");
            }
        }
    }

    @Test
    void recipesDoNotUseRetiredForgeTagNamespace() throws IOException {
        Path recipeRoot = RESOURCES.resolve("data/lavamotron/recipe");
        try (Stream<Path> paths = Files.walk(recipeRoot)) {
            for (Path recipe : paths.filter(path -> path.toString().endsWith(".json")).toList()) {
                assertFalse(
                        Files.readString(recipe).contains("\"forge:"),
                        () -> recipe + " uses a retired forge tag");
            }
        }
    }

    @Test
    void machineModelsMapAllSixIntendedFaceTextures() throws IOException {
        for (String name : new String[] {"lavamotron.json", "lavamotron_on.json"}) {
            Path modelPath = RESOURCES.resolve("assets/lavamotron/models/block").resolve(name);
            JsonObject model = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();
            JsonObject textures = model.getAsJsonObject("textures");
            assertTrue(
                    "minecraft:block/cube".equals(model.get("parent").getAsString()),
                    () -> modelPath + " must use the six-face cube model");
            for (String face : new String[] {"down", "up", "north", "south", "west", "east"}) {
                assertTrue(textures.has(face), () -> modelPath + " is missing texture face " + face);
            }
        }
    }
}
