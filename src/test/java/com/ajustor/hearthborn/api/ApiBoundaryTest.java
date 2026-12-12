package com.ajustor.hearthborn.api;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * L'API publique ne dépend pas du code interne du mod : elle n'importe que l'API, la génétique (Java pur), Java,
 * Minecraft et les événements Fabric. Le mod de test (dans les tests en jeu) n'utilise que l'API (et l'API client),
 * comme un vrai mod compagnon.
 */
class ApiBoundaryTest {
	private static final List<String> API_ALLOWED = List.of("java.", "net.minecraft.", "org.jspecify.", "io.netty.",
			"net.fabricmc.fabric.api.event.", "net.fabricmc.api.", "com.ajustor.hearthborn.api.",
			"com.ajustor.hearthborn.genetics.");
	private static final List<String> MOD_ALLOWED = List.of("java.", "net.minecraft.", "org.jspecify.",
			"net.fabricmc.fabric.api.", "net.fabricmc.api.", "com.ajustor.hearthborn.api.",
			"com.ajustor.hearthborn.genetics.", "com.ajustor.hearthborn.client.api.",
			"com.ajustor.hearthborn.gametest.testmod.");
	private static final Pattern INLINE = Pattern.compile("com\\.ajustor\\.hearthborn\\.[\\w.]+");

	private static List<String> violations(Path root, List<String> allowed) throws IOException {
		List<String> bad = new ArrayList<>();
		try (Stream<Path> files = Files.walk(root)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
				// Les noms qualifiés écrits en ligne comptent aussi.
				Matcher inline = INLINE.matcher(Files.readString(file));
				while (inline.find()) {
					String target = inline.group() + ".";
					if (allowed.stream().noneMatch(target::startsWith)) {
						bad.add(root.relativize(file) + " : " + inline.group());
					}
				}
				for (String line : Files.readAllLines(file)) {
					String l = line.strip();
					if (l.startsWith("import ")) {
						String target = l.substring(7).replace("static ", "").replace(";", "");
						if (allowed.stream().noneMatch(target::startsWith)) {
							bad.add(root.relativize(file) + " : " + target);
						}
					}
				}
			}
		}
		return bad;
	}

	@Test
	void apiImportsOnlyApi() throws IOException {
		assertEquals(List.of(), violations(Path.of("src/main/java/com/ajustor/hearthborn/api"), API_ALLOWED));
	}

	@Test
	void testModUsesOnlyApi() throws IOException {
		assertEquals(List.of(),
				violations(Path.of("src/gametest/java/com/ajustor/hearthborn/gametest/testmod"), MOD_ALLOWED));
	}
}
