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
			new Appearance(Sex.FEMALE, 0.4, 0.7, 0.6, "hearthborn:long", "", "hearthborn:dress", false, false,
					"hearthborn:glasses", "hearthborn:freckles", 0x3C44AA, 0x169C9C);
	/** Les coupes en 3D : les huit de Hearthborn, puis deux du barbier. */
	private static final java.util.List<String> HAIRCUTS = java.util.List.of("hearthborn:short", "hearthborn:long",
			"hearthborn:ponytail", "hearthborn:braids", "hearthborn:bun", "hearthborn:bob", "hearthborn:curly",
			"hearthborn:mohawk", new com.ajustor.hearthborn.appearance.HairCut(3, 1, 2, 0, false).id(),
			new com.ajustor.hearthborn.appearance.HairCut(2, 2, 0, 3, false).id());
	/** Une galerie : chaque nouvelle coupe, pilosité, tenue, accessoire, marque et teinture, sur un mannequin. */
	private static final java.util.List<Appearance> GALLERY = java.util.List.of(
			new Appearance(Sex.FEMALE, 0.5, 0.6, 0.5, "hearthborn:braids", "", "hearthborn:apron", false, true,
					"hearthborn:earrings", "hearthborn:blush", Appearance.NATURAL, Appearance.NATURAL),
			new Appearance(Sex.MALE, 0.7, 0.4, 0.0, "hearthborn:mohawk", "hearthborn:goatee", "hearthborn:cloak", false, true,
					"", "hearthborn:scar", 0x80C71F, Appearance.NATURAL),
			new Appearance(Sex.FEMALE, 0.4, 0.6, 0.6, "hearthborn:bun", "", "hearthborn:robe", false, true,
					"hearthborn:flower", "hearthborn:mole", Appearance.NATURAL, 0xB02E26),
			new Appearance(Sex.MALE, 0.6, 0.5, 0.1, "hearthborn:ponytail", "hearthborn:stubble", "hearthborn:tunic", false, true,
					"hearthborn:scarf", "", Appearance.NATURAL, 0xF9801D),
			new Appearance(Sex.FEMALE, 0.5, 0.5, 0.4, "hearthborn:curly", "", "hearthborn:noble", false, true,
					"hearthborn:headband", "hearthborn:freckles", 0xF38BAA, Appearance.NATURAL),
			new Appearance(Sex.MALE, 0.8, 0.4, 0.0, "hearthborn:long", "hearthborn:sideburns", "hearthborn:worker", false, true,
					"hearthborn:glasses", "", 0xF9FFFE, 0x8932B8));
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
			// Le personnage ne suit pas la souris ; la flèche le tourne (deux fois : de profil).
			context.runOnClient(mc -> {
				for (int i = 0; i < 2; i++) {
					mc.gui.screen().children().stream()
							.filter(c -> c instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("▶"))
							.map(c -> (net.minecraft.client.gui.components.Button) c).findFirst().orElseThrow().onPress(null);
				}
			});
			context.waitTicks(3);
			context.takeScreenshot("editor_turned");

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

			// La galerie des nouvelles apparences, face au joueur.
			// Un mannequin ne meurt pas d'un /kill : on le retire.
			server.runOnServer(s -> s.overworld().getEntitiesOfClass(Mannequin.class, new AABB(-10, -64, -5, 10, -50, 10))
					.forEach(net.minecraft.world.entity.Entity::discard));
			context.waitTicks(2);
			for (int i = 0; i < GALLERY.size(); i++) {
				server.runCommand("summon minecraft:mannequin " + (-3.75 + i * 1.5) + " -60 4 {Rotation:[180f,0f]}");
			}
			context.waitTicks(5);
			server.runOnServer(s -> {
				var all = s.overworld().getEntitiesOfClass(Mannequin.class, new AABB(-10, -64, -5, 10, -50, 10));
				all.sort(java.util.Comparator.comparingDouble(Mannequin::getX));
				check(all.size() == GALLERY.size(), "Mannequins de la galerie : " + all.size());
				for (int i = 0; i < all.size(); i++) {
					all.get(i).setAttached(HbAttachments.GENOME, HbGenes.REGISTRY.randomGenome(new SplittableRandom(100 + i)));
					all.get(i).setAttached(HbAttachments.APPEARANCE, GALLERY.get(i));
				}
			});
			server.runCommand("tp @a 0 -60 -1 0 10");
			context.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
			context.waitTicks(15);
			context.takeScreenshot("gallery");
			// Les coupes en 3D, de près : les huit de Hearthborn et deux du barbier, cinq par cinq, de face, de profil et
			// de dos. Un bandeau et une fleur passent par-dessus les cheveux ; un casque les cache (la tresse, au dos, reste).
			for (int group = 0; group < 2; group++) {
				int g = group;
				server.runOnServer(s -> s.overworld().getEntitiesOfClass(Mannequin.class, new AABB(-10, -64, -5, 10, -50, 10))
						.forEach(net.minecraft.world.entity.Entity::discard));
				context.waitTicks(2);
				for (int i = 0; i < 5; i++) {
					server.runCommand("summon minecraft:mannequin " + (-3 + i * 1.5) + " -60 4 {Rotation:[180f,0f]}");
				}
				context.waitTicks(5);
				server.runOnServer(s -> {
					var all = s.overworld().getEntitiesOfClass(Mannequin.class, new AABB(-10, -64, -5, 10, -50, 10));
					all.sort(java.util.Comparator.comparingDouble((Mannequin m) -> -m.getX()));
					for (int i = 0; i < all.size(); i++) {
						String hair = HAIRCUTS.get(g * 5 + i);
						String accessory = i == 1 ? "hearthborn:headband" : i == 3 ? "hearthborn:flower" : "";
						all.get(i).setAttached(HbAttachments.GENOME, HbGenes.REGISTRY.randomGenome(new SplittableRandom(200 + i)));
						all.get(i).setAttached(HbAttachments.APPEARANCE, new Appearance(i % 2 == 0 ? Sex.FEMALE : Sex.MALE, 0.5,
								0.5, 0.3, hair, "", "hearthborn:tunic", false, true, accessory, "", Appearance.NATURAL,
								Appearance.NATURAL));
					}
					if (g == 1) {
						all.get(4).setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
								new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
					}
				});
				server.runCommand("tp @a 0 -60 0.9 0 8");
				context.waitTicks(10);
				context.takeScreenshot("haircuts_" + g + "_front");
				server.runCommand("tp @a 4.2 -60 1.2 55 8");
				context.waitTicks(10);
				context.takeScreenshot("haircuts_" + g + "_side");
				server.runCommand("tp @a 0 -60 7.1 180 8");
				context.waitTicks(10);
				context.takeScreenshot("haircuts_" + g + "_back");
			}
			// De loin : les humains restent visibles (pas seulement leur nom).
			for (int d : new int[] {16, 48}) {
				server.runCommand("tp @a 0 -59 " + (4 - d) + " 0 5");
				context.waitTicks(10);
				context.takeScreenshot("far_" + d);
			}
			context.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
		}
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(20);
			check(!(context.computeOnClient(mc -> mc.gui.screen()) instanceof EditorScreen),
					"L'éditeur s'ouvre encore alors que le personnage est fait");
			Appearance reloaded = world.getServer().computeOnServer(s -> player(s).getAttached(HbAttachments.APPEARANCE));
			check(saved.equals(reloaded), "Apparence perdue à la réouverture : " + reloaded);

			// Les ciseaux du barbier : un écran pour les cheveux seulement ; on fait sa coupe, réglage par réglage.
			world.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
						new net.minecraft.world.item.ItemStack(com.ajustor.hearthborn.registry.HbItems.BARBER_SCISSORS));
				p.getMainHandItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
			});
			context.waitForScreen(EditorScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("barber");
			// Une frange droite (deux crans), une queue de cheval (un cran), puis de dos.
			press(context, "Fringe", 2);
			press(context, "Back", 1);
			press(context, "▶", 4);
			context.waitTicks(5);
			context.takeScreenshot("barber_custom");
			press(context, "Save", 1);
			context.waitTicks(10);
			Appearance cut = world.getServer().computeOnServer(s -> player(s).getAttached(HbAttachments.APPEARANCE));
			String expected = new com.ajustor.hearthborn.appearance.HairCut(4, 2, 1, 1, false).id();
			check(cut.hair().equals(expected), "Coupe du barbier non enregistrée : " + cut.hair());
			check(cut.outfit().equals(saved.outfit()) && cut.accessory().equals(saved.accessory()),
					"Le barbier a touché à autre chose que les cheveux : " + cut);
			Genome after = world.getServer().computeOnServer(s -> player(s).getAttached(HbAttachments.GENOME));
			check(Math.abs(after.continuous(BaseGenes.MELANIN, -1) - 0.15) < 1e-9, "Le barbier a changé les gènes : " + after);
		}
	}

	/** Presse {@code times} fois le bouton de l'écran dont le texte commence par {@code label}. */
	private static void press(ClientGameTestContext context, String label, int times) {
		// L'écran se refait à chaque réglage : on cherche le bouton à chaque fois.
		for (int i = 0; i < times; i++) {
			context.runOnClient(mc -> mc.gui.screen().children().stream()
					.filter(c -> c instanceof net.minecraft.client.gui.components.AbstractButton b
							&& b.getMessage().getString().startsWith(label))
					.map(c -> (net.minecraft.client.gui.components.AbstractButton) c).findFirst()
					.orElseThrow(() -> new AssertionError("Pas de bouton " + label))
					.onPress(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN, 0, 0)));
		}
	}
}
