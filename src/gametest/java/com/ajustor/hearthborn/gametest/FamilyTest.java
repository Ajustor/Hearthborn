package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.child.HearthbornChild;
import com.ajustor.hearthborn.child.Stage;
import com.ajustor.hearthborn.client.screen.EditorScreen;
import com.ajustor.hearthborn.client.screen.FamilyScreen;
import com.ajustor.hearthborn.client.screen.NameBabyScreen;
import com.ajustor.hearthborn.family.Person;
import com.ajustor.hearthborn.gametest.testmod.FelinePlugin;
import com.ajustor.hearthborn.gametest.testmod.Suitor;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.genetics.GeneValue;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.network.HbNetwork;
import com.ajustor.hearthborn.race.RaceRules;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbComponents;
import com.ajustor.hearthborn.registry.HbGenes;
import com.ajustor.hearthborn.registry.HbItems;
import com.ajustor.hearthborn.social.BabyData;
import com.ajustor.hearthborn.social.Relations;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Jalon 4, sur serveur dédié, avec de vrais gestes : une joueuse (corps féminin, race féline) fréquente, se fiance
 * puis épouse un humain PNJ d'un mod compagnon (corps masculin, humain) à coups de bouquet, bague et alliance ; ils
 * demandent un enfant depuis le livre de famille ; la grossesse avance jour après jour (ventre, effets) ; le bébé naît
 * dans ses bras, reçoit un prénom tapé au clavier et devient un enfant qui ressemble à ses deux parents (race hybride
 * comprise) puis grandit jusqu'à l'âge adulte. Enfin : un enfant blessé à mort revient chez lui, et l'adoption.
 */
public class FamilyTest implements FabricClientGameTest {
	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static Suitor suitor(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(Suitor.class, new AABB(-20, -64, -20, 20, -40, 20)).getFirst();
	}

	private static List<HearthbornChild> children(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(HearthbornChild.class, new AABB(-30, -64, -30, 30, -40, 30));
	}

	private static Person.Stage stage(MinecraftServer server) {
		return Relations.tree(server).stage(player(server).getUUID());
	}

	/** Un vrai clic droit (touche « utiliser »), avec l'objet donné en main. */
	private static void use(ClientGameTestContext context, TestDedicatedServerContext server,
			TestDedicatedServerConnection connection, String item) {
		server.runCommand("item replace entity @a weapon.mainhand with " + item);
		connection.waitForClientboundPackets();
		context.waitTicks(2);
		context.getInput().pressKey(options -> options.keyUse);
		connection.waitForServerboundPackets();
		context.waitTicks(3);
		connection.waitForClientboundPackets();
	}

	private static void click(ClientGameTestContext context, String key) {
		double[] at = context.computeOnClient(mc -> {
			String label = Component.translatable(key).getString();
			AbstractWidget w = mc.gui.screen().children().stream().filter(c -> c instanceof AbstractWidget)
					.map(c -> (AbstractWidget) c).filter(x -> x.getMessage().getString().equals(label)).findFirst()
					.orElseThrow(() -> new AssertionError("Pas de bouton " + key));
			check(w.active, "Bouton inactif : " + key);
			int scale = mc.getWindow().getGuiScale();
			return new double[] {(w.getX() + w.getWidth() / 2.0) * scale, (w.getY() + w.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	/** Lui, à côté d'elle, tourné (corps et tête) vers la caméra. */
	private static void placeSuitor(TestDedicatedServerContext server, double x) {
		server.runOnServer(s -> {
			Suitor him = suitor(s);
			him.snapTo(x, -60, 0, 0, 0);
			him.setYHeadRot(0);
			him.setYBodyRot(0);
		});
	}

	/** Passe un jour (l'horloge avance) et laisse le serveur faire avancer la grossesse. */
	private static void nextDay(ClientGameTestContext context, TestDedicatedServerContext server,
			TestDedicatedServerConnection connection) {
		server.runCommand("time add 24000");
		context.waitTicks(25);
		connection.waitForClientboundPackets();
	}

	private static int dayOnClient(ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			var status = mc.player.getAttached(HbAttachments.PREGNANCY_DAY);
			return status == null ? 0 : status.day();
		});
	}

	/** Le bébé de l'inventaire en main (vraie touche de la barre d'objets), puis utilisé : l'écran du prénom. */
	private static void nameBaby(ClientGameTestContext context, TestDedicatedServerConnection connection, String name) {
		int slot = context.computeOnClient(mc -> {
			var inventory = mc.player.getInventory();
			for (int i = 0; i < 9; i++) {
				if (inventory.getItem(i).is(HbItems.BABY)) {
					return i;
				}
			}
			throw new AssertionError("Pas de bébé dans la barre d'objets");
		});
		context.getInput().pressKey(options -> options.keyHotbarSlots[slot]);
		context.waitTicks(2);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitForScreen(NameBabyScreen.class);
		context.getInput().typeChars(name);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		connection.waitForServerboundPackets();
		context.waitTicks(5);
		connection.waitForClientboundPackets();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				context.waitForScreen(EditorScreen.class);
				context.setScreen(() -> null);
				server.runCommand("time set noon");
				server.runCommand("tp @a 0 -60 0 0 10");
				// Elle : corps féminin, race féline, peau claire.
				Appearance her = new Appearance(Sex.FEMALE, 0.4, 0.6, 0.6, "hearthborn:long", "", "hearthborn:dress", false, false);
				context.runOnClient(mc -> ClientPlayNetworking.send(new HbNetwork.SaveCharacter(her,
						Map.of(BaseGenes.MELANIN, 0.0, BaseGenes.HAIR_DARK, 0.1, BaseGenes.HEIGHT, 0.5), FelinePlugin.FELINE)));
				connection.waitForServerboundPackets();
				// Lui : un humain PNJ, corps masculin, peau foncée, grand.
				server.runCommand("summon hearthborn_testmod:suitor 0 -60 3 {Rotation:[180f,0f]}");
				context.waitTicks(5);
				server.runOnServer(s -> {
					Suitor him = suitor(s);
					Genome genome = HbGenes.REGISTRY.randomGenome(ThreadLocalRandom.current())
							.with(HearthbornApi.RACE_GENE, new GeneValue.Category(HearthbornApi.HUMAN))
							.with(BaseGenes.MELANIN, new GeneValue.Continuous(0.95))
							.with(BaseGenes.HAIR_DARK, new GeneValue.Continuous(0.95))
							.with(BaseGenes.HEIGHT, new GeneValue.Continuous(0.85))
							.with(BaseGenes.FERTILITY, GeneValue.Alleles.DOMINANT);
					him.setGenome(genome);
					him.setAppearance(new Appearance(Sex.MALE, 0.7, 0.4, 0.1, "hearthborn:short", "hearthborn:beard",
							"hearthborn:worker", false, true));
					him.setCustomName(Component.literal("Bastien"));
				});
				server.runOnServer(s -> player(s).setAttached(HbAttachments.GENOME, player(s).getAttached(HbAttachments.GENOME)
						.with(BaseGenes.FERTILITY, GeneValue.Alleles.DOMINANT)));
				connection.waitForClientboundPackets();

				// Les trois étapes, chacune par l'objet offert (vrai clic droit sur lui).
				use(context, server, connection, "hearthborn:bouquet");
				check(server.computeOnServer(FamilyTest::stage) == Person.Stage.COURTING, "Bouquet sans effet");
				use(context, server, connection, "hearthborn:wedding_ring");
				check(server.computeOnServer(FamilyTest::stage) == Person.Stage.COURTING, "Mariage sans fiançailles accepté");
				use(context, server, connection, "hearthborn:engagement_ring");
				check(server.computeOnServer(FamilyTest::stage) == Person.Stage.ENGAGED, "Bague sans effet");
				use(context, server, connection, "hearthborn:wedding_ring");
				check(server.computeOnServer(FamilyTest::stage) == Person.Stage.MARRIED, "Alliance sans effet");

				// Le livre de famille (dos tourné à lui), et la demande d'enfant.
				server.runCommand("tp @a 0 -60 0 180 -30");
				use(context, server, connection, "hearthborn:family_book");
				context.waitForScreen(FamilyScreen.class);
				context.takeScreenshot("family_book_married");
				click(context, "hearthborn.family.ask_child");
				connection.waitForServerboundPackets();
				context.waitTicks(5);
				connection.waitForClientboundPackets();
				check(server.computeOnServer(s -> player(s).hasAttached(HbAttachments.PREGNANCY)), "Pas de grossesse");
				check(dayOnClient(context) == 1, "Jour 1 attendu, client : " + dayOnClient(context));
				Genome expected = server.computeOnServer(s -> player(s).getAttached(HbAttachments.PREGNANCY).child());

				// Les jours passent : effets du matin, ventre.
				nextDay(context, server, connection);
				nextDay(context, server, connection);
				check(dayOnClient(context) == 3, "Jour 3 attendu : " + dayOnClient(context));
				check(server.computeOnServer(s -> player(s).hasEffect(MobEffects.MINING_FATIGUE)), "Pas de fatigue au jour 3");
				nextDay(context, server, connection);
				nextDay(context, server, connection);
				nextDay(context, server, connection);
				check(dayOnClient(context) == 6, "Jour 6 attendu : " + dayOnClient(context));
				// L'indicateur dans l'inventaire.
				context.getInput().pressKey(options -> options.keyInventory);
				context.waitTicks(5);
				context.takeScreenshot("family_inventory_day6");
				context.setScreen(() -> null);
				// Le ventre, de profil : un sosie (PNJ immobile) qui porte la même grossesse qu'elle, vu de côté.
				server.runCommand("tp @e[type=hearthborn_testmod:suitor] 6 -60 6");
				server.runCommand("summon hearthborn_testmod:suitor 0 -60 3.5 {Tags:[\"double\"]}");
				context.waitTicks(5);
				server.runOnServer(s -> {
					Suitor m = s.overworld().getEntitiesOfClass(Suitor.class, new AABB(-5, -64, -5, 5, -50, 5),
							e -> e.entityTags().contains("double")).getFirst();
					m.setAttached(HbAttachments.GENOME, player(s).getAttached(HbAttachments.GENOME));
					m.setAttached(HbAttachments.APPEARANCE, player(s).getAttached(HbAttachments.APPEARANCE));
					m.setAttached(HbAttachments.PREGNANCY_DAY, player(s).getAttached(HbAttachments.PREGNANCY_DAY));
					m.snapTo(0, -60, 3.5, 90, 0);
					m.setYHeadRot(90);
					m.setYBodyRot(90);
				});
				server.runCommand("tp @a 0 -60 1.2 0 10");
				context.runOnClient(mc -> mc.gui.hud.toggle());
				context.waitTicks(10);
				context.takeScreenshot("family_pregnant_side_day6");
				context.runOnClient(mc -> mc.gui.hud.toggle());
				server.runCommand("kill @e[tag=double]");
				server.runCommand("tp @a 0 -60 0 0 0");
				placeSuitor(server, 1.3);
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(10);
				context.takeScreenshot("family_pregnant_day6");
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
				nextDay(context, server, connection);
				nextDay(context, server, connection);
				// Le dernier jour, à midi : la naissance.
				nextDay(context, server, connection);
				check(!server.computeOnServer(s -> player(s).hasAttached(HbAttachments.PREGNANCY)), "Pas de naissance au jour 9");
				BabyData baby = server.computeOnServer(s -> {
					var inventory = player(s).getInventory();
					for (int i = 0; i < inventory.getContainerSize(); i++) {
						BabyData data = inventory.getItem(i).get(HbComponents.BABY);
						if (data != null) {
							return data;
						}
					}
					return null;
				});
				check(baby != null, "Pas de bébé dans les bras");
				check(baby.genome().equals(expected), "Le génome a changé depuis la conception");

				// Son prénom, tapé au clavier : il devient un enfant.
				server.runCommand("tp @a 0 -60 0 180 0");
				nameBaby(context, connection, "Lina");
				List<HearthbornChild> kids = server.computeOnServer(FamilyTest::children);
				check(kids.size() == 1, "Enfants : " + kids.size());
				HearthbornChild lina = kids.getFirst();
				check("Lina".equals(lina.familyName()), "Prénom : " + lina.familyName());
				check(lina.stage() == Stage.BABY, "Stade : " + lina.stage());
				Genome hers = server.computeOnServer(s -> player(s).getAttached(HbAttachments.GENOME));
				Genome his = server.computeOnServer(s -> suitor(s).getAttached(HbAttachments.GENOME));
				Genome child = server.computeOnServer(s -> lina.getAttached(HbAttachments.GENOME));
				// Ressemblance : chaque gène continu entre ceux des parents (à la mutation près) ; race hybride.
				for (String gene : List.of(BaseGenes.MELANIN, BaseGenes.HAIR_DARK, BaseGenes.HEIGHT)) {
					double a = hers.continuous(gene, -1);
					double b = his.continuous(gene, -1);
					double c = child.continuous(gene, -1);
					check(c >= Math.min(a, b) - 0.2 && c <= Math.max(a, b) + 0.2,
							gene + " de l'enfant " + c + " hors de [" + a + ", " + b + "]");
				}
				check(FelinePlugin.HALF_FELINE.equals(RaceRules.raceId(child)), "Race de l'enfant : " + RaceRules.raceId(child));
				check(server.computeOnServer(s -> Relations.tree(s).parents(lina.getUUID()))
						.equals(List.of(server.computeOnServer(s -> player(s).getUUID()),
								server.computeOnServer(s -> suitor(s).getUUID()))), "Parents dans l'arbre");
				Genome seen = context.computeOnClient(mc -> mc.level.getEntity(lina.getId()).getAttached(HbAttachments.GENOME));
				check(child.equals(seen), "Le client ne voit pas le génome de l'enfant");

				// La famille réunie, puis l'enfant devenu adulte.
				server.runCommand("data merge entity @e[type=hearthborn:child,limit=1] {NoAI:1b}");
				server.runCommand("tp @a 0 -60 0 0 0");
				placeSuitor(server, 1.3);
				server.runCommand("tp @e[type=hearthborn:child] -1.2 -60 0 0 0");
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(10);
				context.takeScreenshot("family_newborn");
				server.runCommand("time add 288000");
				context.waitTicks(30);
				connection.waitForClientboundPackets();
				check(server.computeOnServer(s -> children(s).getFirst().stage()) == Stage.ADULT, "Pas adulte après 12 jours");
				check(context.computeOnClient(mc -> ((HearthbornChild) mc.level.getEntity(lina.getId())).stage()) == Stage.ADULT,
						"Le client ne voit pas l'adulte");
				double scale = server.computeOnServer(s -> children(s).getFirst().getAttributeValue(Attributes.SCALE));
				check(scale > 0.84 && scale < 1.11, "Taille adulte : " + scale);
				context.waitTicks(10);
				context.takeScreenshot("family_adult");
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

				// Un enfant blessé à mort revient chez lui (mort définitive désactivée par défaut).
				server.runCommand("damage @e[type=hearthborn:child,limit=1] 1000 minecraft:in_fire");
				context.waitTicks(5);
				check(server.computeOnServer(s -> children(s).size() == 1 && children(s).getFirst().isAlive()),
						"L'enfant est mort pour de bon");

				// L'adoption : un bébé sans lien de sang, au nom du couple.
				server.runCommand("tp @a 0 -60 0 180 -40");
				use(context, server, connection, "hearthborn:adoption_papers");
				nameBaby(context, connection, "Noé");
				Optional<Person> noe = server.computeOnServer(s -> Relations.tree(s).people().stream()
						.filter(p -> p.name().equals("Noé")).findFirst());
				check(noe.isPresent() && noe.get().adopted() && noe.get().parents().size() == 2, "Adoption : " + noe);

				// Le livre de famille montre les deux enfants.
				use(context, server, connection, "hearthborn:family_book");
				context.waitForScreen(FamilyScreen.class);
				context.takeScreenshot("family_book_children");
				context.setScreen(() -> null);
			}
		}
	}
}
