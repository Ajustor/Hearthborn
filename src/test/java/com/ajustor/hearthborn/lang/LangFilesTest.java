package com.ajustor.hearthborn.lang;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Le mod est en français et en anglais : chaque texte existe dans les deux langues. */
class LangFilesTest {
	private static TreeSet<String> keys(String file) throws IOException {
		JsonObject json = JsonParser.parseString(
				Files.readString(Path.of("src/main/resources/assets/hearthborn/lang", file))).getAsJsonObject();
		return new TreeSet<>(json.keySet());
	}

	@Test
	void frenchAndEnglishHaveTheSameKeys() throws IOException {
		assertEquals(keys("en_us.json"), keys("fr_fr.json"));
	}
}
