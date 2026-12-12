package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.child.Children;
import com.ajustor.hearthborn.child.HearthbornChild;
import com.ajustor.hearthborn.child.Stage;
import com.ajustor.hearthborn.child.Task;
import com.ajustor.hearthborn.client.screen.ChildScreen;
import com.ajustor.hearthborn.client.screen.EditorScreen;
import com.ajustor.hearthborn.client.screen.FamilyScreen;
import com.ajustor.hearthborn.config.HearthbornConfig;
import com.ajustor.hearthborn.data.FamilyData;
import com.ajustor.hearthborn.family.FamilyTree;
import com.ajustor.hearthborn.family.Person;
import com.ajustor.hearthborn.gametest.testmod.Suitor;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.network.ChildNetwork;
import com.ajustor.hearthborn.network.HbNetwork;
import com.ajustor.hearthborn.registry.HbEntities;
import com.ajustor.hearthborn.registry.HbGenes;
import com.ajustor.hearthborn.social.Pregnancies;
import com.ajustor.hearthborn.social.Relations;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Jalon 5, sur serveur dédié : la vie du foyer jusqu'à la troisième génération.
 * <ul>
 * <li>Deux familles : la joueuse et un PNJ (famille A), deux PNJ (famille B), chacune avec deux enfants adultes.</li>
 * <li>Un mariage arrangé : la joueuse, depuis le menu de sa fille, la marie au fils de l'autre famille (vrais clics,
 * bouquet, bague, alliance).</li>
 * <li>Un mariage spontané : son fils et la fille de l'autre famille se côtoient, se fréquentent, se fiancent et se
 * marient en trois jours, puis attendent un enfant : la troisième génération naît d'une mère PNJ.</li>
 * <li>Les tâches de quatre jeunes enfants (récolte, bois, pêche, mine) remplissent le coffre du foyer ; un adolescent
 * garde la maison contre un monstre. Le tout sans chute de TPS.</li>
 * <li>La consanguinité (frère et sœur refusés, cousins germains refusés) et la sauvegarde d'un enfant au travail.</li>
 * </ul>
 */
public class HouseholdTest implements FabricClientGameTest {
	private static final int Y = -60;

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static HearthbornChild named(MinecraftServer server, String name) {
		return server.overworld().getEntitiesOfClass(HearthbornChild.class, new AABB(-200, -64, -200, 200, 0, 200),
				c -> c.familyName().equals(name)).getFirst();
	}

	private static Suitor suitor(MinecraftServer server, String name) {
		return server.overworld().getEntitiesOfClass(Suitor.class, new AABB(-200, -64, -200, 200, 0, 200),
				c -> c.familyName().equals(name)).getFirst();
	}

	/** Un PNJ adulte d'une famille fondatrice (mod de test). */
	private static Suitor founder(ServerLevel level, String name, Sex sex, double x, double z) {
		Suitor s = com.ajustor.hearthborn.gametest.testmod.TestMod.SUITOR.create(level, EntitySpawnReason.COMMAND);
		s.snapTo(x, Y, z, 0, 0);
		s.setCustomName(Component.literal(name));
		s.setGenome(HbGenes.REGISTRY.randomGenome(new SplittableRandom(name.hashCode())));
		s.setAppearance(new Appearance(sex, 0.5, 0.5, sex == Sex.FEMALE ? 0.5 : 0, sex == Sex.FEMALE ? "hearthborn:long" : "hearthborn:short",
				"", "hearthborn:tunic", false, true));
		level.addFreshEntity(s);
		return s;
	}

	private static void marry(MinecraftServer server, LivingEntity a, LivingEntity b) {
		FamilyData data = FamilyData.get(server);
		HearthbornHuman ha = Humans.of(a).orElseThrow();
		HearthbornHuman hb = Humans.of(b).orElseThrow();
		Relations.enroll(server, ha);
		Relations.enroll(server, hb);
		for (Person.Stage stage : List.of(Person.Stage.COURTING, Person.Stage.ENGAGED, Person.Stage.MARRIED)) {
			check(data.tree().advance(a.getUUID(), b.getUUID(), stage) == FamilyTree.Refusal.OK, "Mariage " + stage);
		}
		data.setDirty();
	}

	/** Un enfant de ces deux parents, né il y a {@code ageDays} jours, à cet endroit. */
	private static HearthbornChild child(ServerLevel level, String name, Sex sex, LivingEntity mother, LivingEntity father,
			double ageDays, double x, double z) {
		HearthbornHuman m = Humans.of(mother).orElseThrow();
		HearthbornHuman f = Humans.of(father).orElseThrow();
		Genome genome = Pregnancies.childGenome(HbGenes.ensureGenome(m), HbGenes.ensureGenome(f), new SplittableRandom(name.hashCode()));
		HearthbornChild c = (HearthbornChild) Children.spawn(level, new Vec3(x, Y, z), List.of(mother.getUUID(), father.getUUID()),
				List.of(m, f), genome, sex, name, false).orElseThrow().asEntity();
		c.born(c.parents(), level.getOverworldClockTime() - (long) (ageDays * 24000));
		return c;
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

	/** Un vrai clic droit, avec cet objet en main (ou main vide). */
	private static void use(ClientGameTestContext context, TestDedicatedServerContext server,
			TestDedicatedServerConnection connection, String item) {
		server.runCommand(item.isEmpty() ? "item replace entity @a weapon.mainhand with minecraft:air"
				: "item replace entity @a weapon.mainhand with " + item);
		connection.waitForClientboundPackets();
		context.waitTicks(2);
		context.getInput().pressKey(options -> options.keyUse);
		connection.waitForServerboundPackets();
		context.waitTicks(3);
		connection.waitForClientboundPackets();
	}

	private static void nextDay(ClientGameTestContext context, TestDedicatedServerContext server,
			TestDedicatedServerConnection connection) {
		server.runCommand("time add 24000");
		// Assez pour que chaque adulte regarde autour de lui (toutes les 100 ticks).
		context.waitTicks(110);
		connection.waitForClientboundPackets();
	}

	private static int count(Container container, Item item) {
		int n = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			if (container.getItem(i).is(item)) {
				n += container.getItem(i).getCount();
			}
		}
		return n;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				context.waitForScreen(EditorScreen.class);
				context.setScreen(() -> null);
				server.runCommand("time set noon");
				server.runCommand("gamemode creative @a");
				server.runCommand("tp @a 0.5 -60 0.5 0 15");
				context.runOnClient(mc -> ClientPlayNetworking.send(new HbNetwork.SaveCharacter(
						new Appearance(Sex.FEMALE, 0.4, 0.6, 0.6, "hearthborn:long", "", "hearthborn:dress", false, false),
						Map.of(), com.ajustor.hearthborn.api.HearthbornApi.HUMAN)));
				connection.waitForServerboundPackets();
				context.waitTicks(5);
				server.runOnServer(s -> {
					HearthbornConfig.get().spontaneousCouples = false;
					// Pas d'enfant tant que le test ne le demande pas.
					HearthbornConfig.get().npcChildChancePerDay = 0;
					ServerLevel level = s.overworld();
					// Famille A : la joueuse et Bastien ; famille B : Odile et Marc. Deux enfants adultes chacune.
					Suitor bastien = founder(level, "Bastien", Sex.MALE, -6, 6);
					Suitor odile = founder(level, "Odile", Sex.FEMALE, 6, 6);
					Suitor marc = founder(level, "Marc", Sex.MALE, 7, 6);
					marry(s, player(s), bastien);
					marry(s, odile, marc);
					child(level, "Lina", Sex.FEMALE, player(s), bastien, 13, 0.5, 3).setNoAi(true);
					child(level, "Hugo", Sex.MALE, player(s), bastien, 13, -12, 10).setNoAi(true);
					child(level, "Paul", Sex.MALE, odile, marc, 13, 12, 10).setNoAi(true);
					child(level, "Rose", Sex.FEMALE, odile, marc, 13, 14, 10).setNoAi(true);
				});
				context.waitTicks(10);
				check(server.computeOnServer(s -> named(s, "Lina").adult()), "Lina n'est pas adulte");
				// Les objets du mod se fabriquent en survie.
				List<String> missing = server.computeOnServer(s -> List.of("mirror", "bouquet", "engagement_ring", "wedding_ring",
						"family_book", "adoption_papers", "divorce_papers").stream()
						.filter(n -> s.getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(
								net.minecraft.core.registries.Registries.RECIPE,
								net.minecraft.resources.Identifier.fromNamespaceAndPath("hearthborn", n))).isEmpty())
						.toList());
				check(missing.isEmpty(), "Recettes absentes : " + missing);

				// La consanguinité : frère et sœur refusés.
				String siblings = server.computeOnServer(s -> Relations.refusal(s, named(s, "Lina"), named(s, "Hugo"),
						Request.COURT).map(Component::getString).orElse(""));
				check(!siblings.isEmpty(), "Frère et sœur acceptés");

				// Le mariage arrangé : le menu de Lina (vrai clic droit, main vide), « Arranger un mariage »...
				context.waitTicks(5);
				use(context, server, connection, "");
				context.waitForScreen(ChildScreen.class);
				context.takeScreenshot("household_child_menu_adult");
				click(context, "hearthborn.child.menu.arrange");
				context.waitTicks(3);
				// ... puis le bouquet, la bague et l'alliance offerts à Paul, en son nom.
				server.runCommand("tp @e[type=hearthborn:child,name=Lina] -2 -60 3");
				server.runCommand("tp @e[type=hearthborn:child,name=Paul] 0.5 -60 3");
				context.waitTicks(5);
				for (String item : List.of("hearthborn:bouquet", "hearthborn:engagement_ring", "hearthborn:wedding_ring")) {
					use(context, server, connection, item);
				}
				check(server.computeOnServer(s -> Relations.tree(s).married(named(s, "Lina").getUUID(), named(s, "Paul").getUUID())),
						"Mariage arrangé raté : " + server.computeOnServer(s -> Relations.tree(s).stage(named(s, "Lina").getUUID())));

				// Le mariage spontané : Hugo et Rose se côtoient, trois jours.
				server.runCommand("tp @e[type=hearthborn:child,name=Hugo] 30 -60 -10");
				server.runCommand("tp @e[type=hearthborn:child,name=Rose] 32 -60 -10");
				server.runOnServer(s -> HearthbornConfig.get().spontaneousCouples = true);
				context.waitTicks(110);
				check(server.computeOnServer(s -> Relations.tree(s).stage(named(s, "Hugo").getUUID())) == Person.Stage.COURTING,
						"Hugo et Rose ne se fréquentent pas");
				// Le mariage n'est pas obligatoire : un couple qui se fréquente peut déjà avoir un enfant.
				String courtingChild = server.computeOnServer(s -> Relations.refusal(s, named(s, "Hugo"), named(s, "Rose"),
						Request.CHILD).map(Component::getString).orElse(""));
				check(courtingChild.isEmpty(), "Enfant refusé à un couple non marié : " + courtingChild);
				nextDay(context, server, connection);
				nextDay(context, server, connection);
				check(server.computeOnServer(s -> Relations.tree(s).married(named(s, "Hugo").getUUID(), named(s, "Rose").getUUID())),
						"Mariage spontané raté : " + server.computeOnServer(s -> Relations.tree(s).stage(named(s, "Hugo").getUUID())));

				// Mariés : un enfant le lendemain (chance forcée), puis neuf jours.
				server.runOnServer(s -> HearthbornConfig.get().npcChildChancePerDay = 1);
				nextDay(context, server, connection);
				check(server.computeOnServer(s -> named(s, "Rose").hasAttached(com.ajustor.hearthborn.registry.HbAttachments.PREGNANCY)),
						"Rose n'attend pas d'enfant");
				server.runOnServer(s -> HearthbornConfig.get().npcChildChancePerDay = 0);
				for (int day = 0; day < 9 && server.computeOnServer(s -> named(s, "Rose")
						.hasAttached(com.ajustor.hearthborn.registry.HbAttachments.PREGNANCY)); day++) {
					server.runCommand("time add 24000");
					context.waitTicks(30);
				}
				UUID hugo = server.computeOnServer(s -> named(s, "Hugo").getUUID());
				UUID rose = server.computeOnServer(s -> named(s, "Rose").getUUID());
				List<String> thirdGeneration = server.computeOnServer(s -> {
					List<List<Person>> descendants = Relations.tree(s).descendants(player(s).getUUID(), 3);
					return descendants.size() < 2 ? List.<String>of() : descendants.get(1).stream().map(Person::name).toList();
				});
				check(!thirdGeneration.isEmpty(), "Pas de troisième génération");
				HearthbornChild grandchild = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(HearthbornChild.class,
						new AABB(-200, -64, -200, 200, 0, 200), c -> c.parents().contains(rose)).getFirst());
				check(grandchild.parents().contains(hugo), "Parents de la petite-fille : " + grandchild.parents());
				check(grandchild.stage() == Stage.BABY, "Stade du nouveau-né : " + grandchild.stage());
				check(server.computeOnServer(s -> Relations.tree(s).inbreeding(grandchild.getUUID())) == 0, "Consanguinité inattendue");
				// Les cousins germains (petits-enfants des mêmes grands-parents) ne pourront pas se marier.
				double cousins = server.computeOnServer(s -> {
					FamilyTree tree = Relations.tree(s);
					UUID lina = named(s, "Lina").getUUID();
					UUID cousin = UUID.randomUUID();
					tree.addChild(cousin, "Cousin", List.of(lina, named(s, "Paul").getUUID()), false);
					double k = tree.kinship(cousin, grandchild.getUUID());
					return k;
				});
				check(Math.abs(cousins - 0.125) < 1e-9, "Doubles cousins germains : " + cousins);

				// Les tâches : un champ de blé mûr, un arbre, une mare, un minerai, le coffre du foyer.
				server.runCommand("fill 54 -61 54 58 -61 58 minecraft:farmland");
				server.runCommand("fill 54 -60 54 58 -60 58 minecraft:wheat[age=7]");
				server.runCommand("place feature minecraft:oak 62 -60 50");
				server.runCommand("fill 48 -61 58 50 -61 60 minecraft:water");
				server.runCommand("setblock 56 -60 48 minecraft:iron_ore");
				server.runCommand("setblock 52 -60 52 minecraft:chest");
				server.runCommand("tp @a 52.5 -60 50.5 0 40");
				context.waitTicks(10);
				use(context, server, connection, "hearthborn:family_book");
				check(server.computeOnServer(s -> FamilyData.get(s).chest(player(s).getUUID()).isPresent()), "Coffre du foyer non désigné");
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					Suitor bastien = suitor(s, "Bastien");
					child(level, "Iris", Sex.FEMALE, player(s), bastien, 5, 55, 52);
					child(level, "Tom", Sex.MALE, player(s), bastien, 5, 56, 52);
					child(level, "Léa", Sex.FEMALE, player(s), bastien, 5, 57, 52);
					child(level, "Malo", Sex.MALE, player(s), bastien, 5, 54, 52);
					child(level, "Jules", Sex.MALE, player(s), bastien, 9, 53, 50);
				});
				context.waitTicks(10);
				// Iris : la récolte, par son menu (vrais clics).
				server.runCommand("tp @e[type=hearthborn:child,name=Iris] 52.5 -60 51.5");
				server.runCommand("tp @a 52.5 -60 49.5 0 30");
				context.waitTicks(5);
				use(context, server, connection, "");
				context.waitForScreen(ChildScreen.class);
				click(context, "hearthborn.task.harvest");
				connection.waitForServerboundPackets();
				context.waitTicks(3);
				connection.waitForClientboundPackets();
				context.takeScreenshot("household_child_menu_task");
				context.setScreen(() -> null);
				check(server.computeOnServer(s -> named(s, "Iris").task()) == Task.HARVEST, "Iris ne récolte pas");
				server.runOnServer(s -> {
					ServerPlayer p = player(s);
					p.teleportTo(55, Y, 52);
					ChildNetwork.command(p, named(s, "Tom").getId(), "task:wood");
					ChildNetwork.command(p, named(s, "Léa").getId(), "task:fish");
					ChildNetwork.command(p, named(s, "Malo").getId(), "task:mine");
					ChildNetwork.command(p, named(s, "Jules").getId(), "task:guard");
					p.teleportTo(52, Y, 46);
				});
				// Chaque demande renvoie le menu de l'enfant : on le ferme.
				connection.waitForClientboundPackets();
				context.waitTicks(2);
				context.setScreen(() -> null);
				server.runCommand("summon minecraft:husk 53 -60 56");
				// Au travail, pendant que les adultes et la troisième génération vivent leur vie.
				context.waitTicks(400);
				context.takeScreenshot("household_working");
				long worst = 0;
				for (int i = 0; i < 6; i++) {
					context.waitTicks(200);
					worst = Math.max(worst, server.computeOnServer(MinecraftServer::getAverageTickTimeNanos));
				}
				long worstMs = worst / 1_000_000;
				System.out.println("HOUSEHOLD mspt max moyen " + worstMs);
				check(worstMs < 50, "Le serveur rame : " + worstMs + " ms par tick");
				Map<String, Integer> chest = server.computeOnServer(s -> {
					Container c = (Container) s.overworld().getBlockEntity(new BlockPos(52, Y, 52));
					// La pêche : tout ce qui ne vient pas des autres tâches (poissons, mais aussi quelques déchets).
					int fished = 0;
					for (int i = 0; i < c.getContainerSize(); i++) {
						ItemStack stack = c.getItem(i);
						if (!stack.isEmpty() && !List.of(Items.WHEAT, Items.WHEAT_SEEDS, Items.OAK_LOG, Items.RAW_IRON).contains(stack.getItem())) {
							fished += stack.getCount();
						}
					}
					return Map.of("wheat", count(c, Items.WHEAT), "log", count(c, Items.OAK_LOG), "iron", count(c, Items.RAW_IRON),
							"fish", fished);
				});
				String carried = server.computeOnServer(s -> List.of("Iris", "Tom", "Léa", "Malo").stream()
						.map(n -> n + "=" + named(s, n).carried()).toList().toString());
				System.out.println("HOUSEHOLD coffre " + chest + " poches " + carried + " minerai "
						+ server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(56, Y, 48)).toString() + " malo "
						+ named(s, "Malo").position() + " " + named(s, "Malo").task() + " home " + named(s, "Malo").home()
						+ " items au sol " + s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
								new AABB(30, -64, 30, 80, 0, 80)).stream().map(e -> e.getItem().toString()).toList()));
				check(chest.get("wheat") > 0, "Pas de blé au coffre : " + chest + " " + carried);
				check(chest.get("log") > 0, "Pas de bois au coffre : " + chest + " " + carried);
				// Le minerai extrait ; le fer au coffre (ou encore en poche, si Malo n'est pas rentré).
				check(server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(56, Y, 48)).isAir()), "Minerai non extrait");
				check(chest.get("iron") > 0 || carried.contains("raw_iron"), "Fer perdu : " + chest + " " + carried);
				check(server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(55, Y, 55)).getBlock()
						== net.minecraft.world.level.block.Blocks.WHEAT), "Le blé n'est pas replanté");
				boolean husk = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Husk.class,
						new AABB(30, -64, 30, 80, 0, 80), h -> h.isAlive() && h.getHealth() >= h.getMaxHealth()).isEmpty());
				check(husk, "Le monstre n'a pas été combattu");
				// La pêche est plus lente : du poisson au coffre ou en poche.
				check(chest.get("fish") > 0 || server.computeOnServer(s -> !named(s, "Léa").carried().isEmpty()),
						"Léa n'a rien pêché : " + carried);

				// La sauvegarde d'un enfant au travail : tâche, maison, poches.
				String reloaded = server.computeOnServer(s -> {
					HearthbornChild malo = named(s, "Malo");
					malo.carry(new ItemStack(Items.RAW_GOLD, 3));
					TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, s.registryAccess());
					malo.saveWithoutId(out);
					HearthbornChild copy = HbEntities.CHILD.create(s.overworld(), EntitySpawnReason.LOAD);
					copy.load(TagValueInput.create(ProblemReporter.DISCARDING, s.registryAccess(), out.buildResult()));
					return copy.task() + " " + copy.home().equals(malo.home()) + " " + copy.carriedCount() + " "
							+ copy.parents().equals(malo.parents());
				});
				check(reloaded.startsWith("MINE true") && reloaded.endsWith("true") && !reloaded.contains(" 0 "),
						"Rechargement : " + reloaded);

				// Le livre de famille : enfants et petits-enfants.
				server.runCommand("tp @a 52 -60 46 180 -60");
				use(context, server, connection, "hearthborn:family_book");
				context.waitForScreen(FamilyScreen.class);
				context.takeScreenshot("household_family_book");
				context.setScreen(() -> null);
				// La troisième génération et ses parents.
				server.runOnServer(s -> {
					HearthbornChild baby = s.overworld().getEntitiesOfClass(HearthbornChild.class,
							new AABB(-200, -64, -200, 200, 0, 200), c -> c.parents().contains(rose)).getFirst();
					baby.setNoAi(true);
					baby.snapTo(31, Y, -8, 180, 0);
					named(s, "Hugo").snapTo(30, Y, -8, 180, 0);
					named(s, "Rose").snapTo(32, Y, -8, 180, 0);
					for (LivingEntity e : List.<LivingEntity>of(baby, named(s, "Hugo"), named(s, "Rose"))) {
						e.setYHeadRot(180);
						e.setYBodyRot(180);
					}
				});
				server.runCommand("tp @a 31 -60 -12 0 10");
				context.waitTicks(10);
				context.takeScreenshot("household_third_generation");
			}
		}
	}
}
