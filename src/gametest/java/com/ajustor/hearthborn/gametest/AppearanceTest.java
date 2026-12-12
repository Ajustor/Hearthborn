package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.client.screen.EditorScreen;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.network.HbNetwork;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbGenes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.SplittableRandom;

/**
 * Jalon 2 : l'éditeur s'ouvre à la première venue ; ce qu'il envoie est appliqué par le serveur (un gène forgé est
 * ignoré) ; le joueur et un autre humain (un mannequin portant un génome) sont dessinés avec leur skin composé ;
 * tout survit à la réouverture du monde.
 */
public class AppearanceTest implements FabricClientGameTest {
	private static final Appearance PLAYER_LOOK =
			new Appearance(Sex.FEMALE, 0.4, 0.7, 0.6, "hearthborn:long", "", "hearthborn:dress", false, false);
	private static final Appearance MANNEQUIN_LOOK =
			new Appearance(Sex.MALE, 0.8, 0.4, 0.0, "hearthborn:short", "hearthborn:beard", "hearthborn:worker", false, true);

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static Mannequin mannequin(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(Mannequin.class, new AABB(-5, -64, -5, 5, -50, 10)).getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		Appearance saved;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			var server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamemode creative @a");
			server.runCommand("tp @a 0 -60 0 0 0");
			context.waitForScreen(EditorScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("editor_first_join");

			// Ce que l'éditeur envoie : le serveur garde les gènes éditables, ignore le gène forgé et la fertilité.
			context.runOnClient(mc -> ClientPlayNetworking.send(new HbNetwork.SaveCharacter(PLAYER_LOOK, Map.of(
					BaseGenes.MELANIN, 0.15, BaseGenes.HAIR_DARK, 0.05, BaseGenes.HAIR_RED, 0.9, BaseGenes.EYE_HUE, 0.35,
					BaseGenes.HEIGHT, 0.0, "forged:gene", 0.5, BaseGenes.FERTILITY, 1.0), "hearthborn:human")));
			context.setScreen(() -> null);
			context.waitTicks(10);
			Genome genome = server.computeOnServer(s -> player(s).getAttached(HbAttachments.GENOME));
			check(Math.abs(genome.continuous(BaseGenes.MELANIN, -1) - 0.15) < 1e-9, "Mélanine non appliquée : " + genome);
			check(genome.get("forged:gene").isEmpty(), "Gène forgé accepté");
			check(genome.get(BaseGenes.FERTILITY).orElseThrow() instanceof GeneValue.Alleles, "Fertilité écrasée");
			saved = server.computeOnServer(s -> player(s).getAttached(HbAttachments.APPEARANCE));
			check(saved != null && saved.customized() && saved.hair().equals("hearthborn:long"), "Apparence non enregistrée : " + saved);
			double scale = server.computeOnServer(s -> player(s).getAttributeValue(Attributes.SCALE));
			check(Math.abs(scale - 0.85) < 1e-6, "Échelle attendue 0,85, obtenue " + scale);
			Appearance seen = context.computeOnClient(mc -> mc.player.getAttached(HbAttachments.APPEARANCE));
			check(saved.equals(seen), "Le client ne voit pas l'apparence : " + seen);

			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			context.takeScreenshot("player_custom");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			// Un autre humain, vu par ce client : un mannequin qui porte un génome et une apparence.
			server.runCommand("summon minecraft:mannequin 0 -60 3 {Rotation:[180f,0f]}");
			context.waitTicks(5);
			Genome other = HbGenes.REGISTRY.randomGenome(new SplittableRandom(42))
					.with(BaseGenes.MELANIN, new GeneValue.Continuous(0.85))
					.with(BaseGenes.HAIR_DARK, new GeneValue.Continuous(0.95))
					.with(BaseGenes.HEIGHT, new GeneValue.Continuous(1.0))
					// Un autre humain d'une race d'un mod compagnon : ses oreilles se voient aussi.
					.with(com.ajustor.hearthborn.api.HearthbornApi.RACE_GENE,
							new GeneValue.Category(com.ajustor.hearthborn.gametest.testmod.FelinePlugin.FELINE));
			server.runOnServer(s -> {
				Mannequin m = mannequin(s);
				m.setAttached(HbAttachments.GENOME, other);
				m.setAttached(HbAttachments.APPEARANCE, MANNEQUIN_LOOK);
			});
			context.waitTicks(10);
			Appearance otherSeen = context.computeOnClient(mc -> mc.level.getEntitiesOfClass(Mannequin.class,
					new AABB(-5, -64, -5, 5, -50, 10)).getFirst().getAttached(HbAttachments.APPEARANCE));
			check(MANNEQUIN_LOOK.equals(otherSeen), "Le client ne voit pas l'apparence de l'autre : " + otherSeen);
			context.takeScreenshot("other_human");
		}
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(20);
			check(!(context.computeOnClient(mc -> mc.gui.screen()) instanceof EditorScreen),
					"L'éditeur s'ouvre encore alors que le personnage est fait");
			Appearance reloaded = world.getServer().computeOnServer(s -> player(s).getAttached(HbAttachments.APPEARANCE));
			check(saved.equals(reloaded), "Apparence perdue à la réouverture : " + reloaded);
		}
	}
}
