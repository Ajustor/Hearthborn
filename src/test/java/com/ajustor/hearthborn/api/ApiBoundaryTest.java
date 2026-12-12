package com.ajustor.hearthborn.api;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * L'API publique ne dépend pas du code interne du mod : elle n'importe que l'API, la génétique (Java pur), Java,
 * Minecraft et les événements Fabric. Le mod de test (dans les tests en jeu) n'utilise que l'API, comme un vrai mod
 * compagnon.
 */
class ApiBoundaryTest {
	private static final List<String> ALLOWED = List.of("java.", "net.minecraft.", "org.jspecify.",
			"net.fabricmc.fabric.api.event.", "net.fabricmc.api.", "com.ajustor.hearthborn.api.",
			"com.ajustor.hearthborn.genetics.");

	private static List<String> violations(Path root) throws IOException {
		List<String> bad = new ArrayList<>();
		try (Stream<Path> files = Files.walk(root)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
				// Les noms qualifiés écrits en ligne comptent aussi.
				var inline = java.util.regex.Pattern.compile("com\\.ajustor\\.hearthborn\\.(\\w+)").matcher(Files.readString(file));
				while (inline.find()) {
					if (!List.of("api", "genetics", "gametest").contains(inline.group(1))) {
						bad.add(root.relativize(file) + " : com.ajustor.hearthborn." + inline.group(1));
					}
				}
				for (String line : Files.readAllLines(file)) {
					String l = line.strip();
					if (l.startsWith("import ")) {
						String target = l.substring(7).replace("static ", "").replace(";", "");
						if (ALLOWED.stream().noneMatch(target::startsWith)) {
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
		assertEquals(List.of(), violations(Path.of("src/main/java/com/ajustor/hearthborn/api")));
	}

	@Test
	void testModUsesOnlyApi() throws IOException {
		Path root = Path.of("src/gametest/java/com/ajustor/hearthborn/gametest/testmod");
		assertEquals(List.of(), violations(root).stream().filter(v -> !v.contains("hearthborn.gametest.testmod")).toList());
	}
}
