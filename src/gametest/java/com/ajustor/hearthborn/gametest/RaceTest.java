package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.client.look.HumanLook;
import com.ajustor.hearthborn.client.screen.EditorScreen;
import com.ajustor.hearthborn.gametest.testmod.FelinePlugin;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.genetics.Inheritance;
import com.ajustor.hearthborn.race.RaceRules;
import com.ajustor.hearthborn.race.RaceStore;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbGenes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.phys.AABB;

import java.util.Optional;
import java.util.SplittableRandom;

/**
 * Jalon 3, sur serveur dédié : le mod de test ajoute une race en code (féline : oreilles, queue, yeux fixés, cheveux
 * contraints) et une en JSON (lézard, écailles) sans toucher à Hearthborn. Le client les reçoit par le réseau ; le
 * joueur choisit la race dans l'éditeur, de vrais clics à l'appui, et les curseurs restent dans les bornes de la race ;
 * un JSON invalide est ignoré ; un félin et un humain font un demi-félin.
 */
public class RaceTest implements FabricClientGameTest {
	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** Le widget de l'éditeur dont le texte commence par ce libellé traduit. */
	private static Optional<AbstractWidget> widget(Minecraft mc, String key) {
		String label = Component.translatable(key).getString();
		if (!(mc.gui.screen() instanceof EditorScreen screen)) {
			return Optional.empty();
		}
		return screen.children().stream().filter(c -> c instanceof AbstractWidget)
				.map(c -> (AbstractWidget) c)
				.filter(w -> w.getMessage().getString().startsWith(label)).findFirst();
	}

	/** Un vrai clic de souris sur un widget, à une fraction de sa largeur. */
	private static void click(ClientGameTestContext context, String key, double along) {
		double[] at = context.computeOnClient(mc -> {
			AbstractWidget w = widget(mc, key).orElseThrow(() -> new AssertionError("Pas de widget " + key));
			int scale = mc.getWindow().getGuiScale();
			return new double[] {(w.getX() + 1 + (w.getWidth() - 2) * along) * scale, (w.getY() + w.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private static Genome draft(Minecraft mc) {
		return HumanLook.of(mc.player).genome();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				context.waitForScreen(EditorScreen.class);
				server.runCommand("time set noon");
				server.runCommand("tp @a 0 -60 0 0 0");
				connection.waitForClientboundPackets();

				check(context.computeOnClient(mc -> RaceStore.CLIENT.get(FelinePlugin.FELINE).isPresent()),
						"Le client n'a pas reçu la race du code");
				check(context.computeOnClient(mc -> RaceStore.CLIENT.get(FelinePlugin.LIZARD).isPresent()),
						"Le client n'a pas reçu la race du data pack");
				check(server.computeOnServer(s -> RaceStore.SERVER.get("hearthborn_testmod:broken").isEmpty()),
						"Une race invalide a été chargée");

				// L'éditeur : on clique sur le bouton de race jusqu'à la race féline (le demi-félin n'est pas proposé).
				for (int i = 0; i < 5 && !context.computeOnClient(mc -> FelinePlugin.FELINE.equals(RaceRules.raceId(draft(mc)))); i++) {
					check(context.computeOnClient(mc -> !FelinePlugin.HALF_FELINE.equals(
							((CycleButton<?>) widget(mc, "hearthborn.editor.race").orElseThrow()).getValue())),
							"Une race non sélectionnable est proposée");
					click(context, "hearthborn.editor.race", 0.5);
				}
				check(context.computeOnClient(mc -> FelinePlugin.FELINE.equals(RaceRules.raceId(draft(mc)))),
						"Le bouton de race n'a pas donné la race féline");
				check(context.computeOnClient(mc -> widget(mc, "hearthborn.editor.eye_hue").isEmpty()),
						"Le curseur d'un gène fixé par la race est affiché");
				// Curseurs poussés au maximum : la race borne la peau à 0,6, la contrainte les cheveux à 0,5.
				click(context, "hearthborn.editor.skin", 1);
				click(context, "hearthborn.editor.hair_dark", 1);
				Genome drafted = context.computeOnClient(RaceTest::draft);
				check(Math.abs(drafted.continuous(BaseGenes.MELANIN, -1) - 0.6) < 1e-6, "Peau du brouillon : " + drafted);
				check(Math.abs(drafted.continuous(BaseGenes.HAIR_DARK, -1) - FelinePlugin.MAX_FELINE_HAIR_DARK) < 1e-6,
						"Contrainte ignorée dans l'éditeur : " + drafted);
				context.takeScreenshot("race_editor_feline");
				click(context, "hearthborn.editor.save", 0.5);
				connection.waitForServerboundPackets();
				context.waitTicks(5);
				connection.waitForClientboundPackets();
				check(context.computeOnClient(mc -> mc.gui.screen() == null), "L'éditeur ne s'est pas fermé");

				Genome genome = server.computeOnServer(s -> player(s).getAttached(HbAttachments.GENOME));
				check(FelinePlugin.FELINE.equals(RaceRules.raceId(genome)), "Race non appliquée : " + genome);
				check(genome.continuous(BaseGenes.MELANIN, -1) <= 0.6 + 1e-9, "Peau hors des bornes : " + genome);
				check(genome.continuous(BaseGenes.HAIR_DARK, -1) <= FelinePlugin.MAX_FELINE_HAIR_DARK + 1e-9,
						"Contrainte ignorée par le serveur : " + genome);
				check(genome.continuous(BaseGenes.EYE_HUE, -1) == FelinePlugin.FELINE_EYES, "Gène fixé non appliqué : " + genome);
				check(genome.get(FelinePlugin.TAIL_LENGTH).isPresent(), "Le gène du mod de test manque");
				Genome seen = context.computeOnClient(mc -> mc.player.getAttached(HbAttachments.GENOME));
				check(genome.equals(seen), "Le client ne voit pas la race");
				check(context.computeOnClient(mc -> HearthbornApi.get().raceOf(mc.player).isPresent()),
						"L'API ne trouve pas la race côté client");

				// L'hybride déclaré par le plugin.
				GeneValue child = server.computeOnServer(s -> HbGenes.REGISTRY.get(HearthbornApi.RACE_GENE).orElseThrow()
						.inherit(new GeneValue.Category(HearthbornApi.HUMAN), new GeneValue.Category(FelinePlugin.FELINE),
								new Inheritance.Context(new SplittableRandom(5), 0.05)));
				check(new GeneValue.Category(FelinePlugin.HALF_FELINE).equals(child), "Hybride ignoré : " + child);

				// De face, tête penchée : les oreilles suivent la tête.
				server.runCommand("tp @a 0 -60 0 0 35");
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(10);
				context.takeScreenshot("race_feline_head_down");
				// Un autre félin, de profil : la queue se voit.
				server.runCommand("tp @a 0 -60 0 0 10");
				server.runCommand("summon minecraft:mannequin 0 -60 3 {Rotation:[90f,0f]}");
				context.waitTicks(5);
				server.runOnServer(s -> {
					Mannequin m = s.overworld().getEntitiesOfClass(Mannequin.class, new AABB(-5, -64, -5, 5, -50, 10)).getFirst();
					m.setAttached(HbAttachments.GENOME, genome);
					m.setAttached(HbAttachments.APPEARANCE, new Appearance(Sex.MALE, 0.5, 0.5, 0.2, "hearthborn:short", "",
							"hearthborn:worker", false, true));
				});
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
				context.waitTicks(10);
				context.takeScreenshot("race_feline_side");

				// Une race qu'on ne choisit pas (le demi-félin, comme une race de Mushoku) : l'éditeur ne permet pas de la
				// quitter, et le serveur refuse un paquet forgé.
				server.runCommand("hearthborn race @a " + FelinePlugin.HALF_FELINE);
				context.waitTicks(5);
				connection.waitForClientboundPackets();
				context.setScreen(EditorScreen::new);
				check(context.computeOnClient(mc -> widget(mc, "hearthborn.editor.race").isEmpty()),
						"L'éditeur propose de quitter une race non sélectionnable");
				context.setScreen(() -> null);
				context.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
						new com.ajustor.hearthborn.network.HbNetwork.SaveCharacter(mc.player.getAttachedOrElse(
								HbAttachments.APPEARANCE, Appearance.DEFAULT), java.util.Map.of(), HearthbornApi.HUMAN)));
				connection.waitForServerboundPackets();
				context.waitTicks(2);
				check(FelinePlugin.HALF_FELINE.equals(RaceRules.raceId(server.computeOnServer(
						s -> player(s).getAttached(HbAttachments.GENOME)))), "Le serveur a laissé quitter une race non sélectionnable");

				// La race déclarée en JSON, par la commande.
				server.runCommand("kill @e[type=minecraft:mannequin]");
				server.runCommand("hearthborn race @a " + FelinePlugin.LIZARD);
				server.runCommand("tp @a 0 -60 0 0 0");
				context.waitTicks(10);
				Genome lizard = server.computeOnServer(s -> player(s).getAttached(HbAttachments.GENOME));
				check(FelinePlugin.LIZARD.equals(RaceRules.raceId(lizard)), "Commande de race sans effet");
				// La même race une seconde fois (Mushoku le fait à chaque connexion) : le génome ne bouge pas.
				server.runCommand("hearthborn race @a " + FelinePlugin.LIZARD);
				context.waitTicks(2);
				check(lizard.equals(server.computeOnServer(s -> player(s).getAttached(HbAttachments.GENOME))),
						"Redonner la même race a changé le génome");
				double m = lizard.continuous(BaseGenes.MELANIN, -1);
				check(m >= 0.2 - 1e-9 && m <= 0.8 + 1e-9, "Peau hors des bornes du lézard : " + m);
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(10);
				context.takeScreenshot("race_lizard_front");
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			}
		}
	}
}
