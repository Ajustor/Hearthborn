package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.HearthbornApi;
import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Humans;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.api.family.Request;
import com.ajustor.hearthborn.client.api.HearthbornClientApi;
import com.ajustor.hearthborn.client.screen.EditorScreen;
import com.ajustor.hearthborn.family.Person;
import com.ajustor.hearthborn.gametest.testmod.TestMod;
import com.ajustor.hearthborn.gametest.testmod.Townsfolk;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.social.Relations;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelData;

import java.util.List;
import java.util.UUID;

/**
 * Un mod qui ne dépend pas de Hearthborn (comme MineCities) : ses PNJ deviennent humains par un adaptateur, et il
 * décide lui-même de leurs couples et de leurs naissances, que Hearthborn inscrit dans l'arbre et dont il transmet les
 * gènes. Sur serveur dédié.
 */
public class MirrorTest implements FabricClientGameTest {
	private static final int Y = -60;

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static Townsfolk named(MinecraftServer server, String name) {
		return server.overworld().getEntitiesOfClass(Townsfolk.class, new AABB(-50, -64, -50, 50, 0, 50),
				t -> t.getName().getString().equals(name)).getFirst();
	}

	private static HearthbornHuman human(MinecraftServer server, String name) {
		return Humans.of(named(server, name)).orElseThrow();
	}

	private static Townsfolk spawn(ServerLevel level, String name, Sex sex, double x) {
		Townsfolk t = TestMod.TOWNSFOLK.create(level, EntitySpawnReason.COMMAND);
		t.snapTo(x, Y, 4, 180, 0);
		t.setYHeadRot(180);
		t.setYBodyRot(180);
		t.setCustomName(Component.literal(name));
		level.addFreshEntity(t);
		Humans.of(t).orElseThrow().setAppearance(new Appearance(sex, 0.5, 0.5, sex == Sex.FEMALE ? 0.5 : 0,
				sex == Sex.FEMALE ? "hearthborn:long" : "hearthborn:short", "", "hearthborn:tunic", false, true));
		return t;
	}

	private static ServerPlayer.RespawnConfig at(ServerLevel level, int x) {
		return new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(level.dimension(), new BlockPos(x, -60, 0), 0, 0), false);
	}

	/**
	 * Le joueur et un second joueur (factice, mis dans la liste des connectés) : pas mariés, rien n'est partagé ; mariés,
	 * le lit de l'un devient celui de l'autre ; le partage ne revient pas à l'envoyeur.
	 */
	private static String sharedRespawn(MinecraftServer s) {
		ServerLevel level = s.overworld();
		ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
		ServerPlayer partner = FakePlayer.get(level, new GameProfile(UUID.randomUUID(), "Camille"));
		s.getPlayerList().getPlayers().add(partner);
		try {
			StringBuilder out = new StringBuilder();
			player.setRespawnPosition(at(level, 10), true);
			out.append(at(level, 10).isSamePosition(partner.getRespawnConfig()) ? "partagé sans mariage" : "seul");
			if (!HearthbornApi.get().record(Humans.of(player).orElseThrow(), Humans.of(partner).orElseThrow(), Request.MARRY)) {
				return out + ", mariage refusé";
			}
			player.setRespawnPosition(at(level, 20), true);
			out.append(at(level, 20).isSamePosition(partner.getRespawnConfig()) ? ", partagé" : ", pas partagé");
			partner.setRespawnPosition(at(level, 30), false);
			out.append(at(level, 20).isSamePosition(player.getRespawnConfig()) ? ", pas renvoyé" : ", renvoyé");
			// Absente : le point l'attend, et lui est donné à sa venue.
			s.getPlayerList().getPlayers().remove(partner);
			player.setRespawnPosition(at(level, 40), true);
			out.append(at(level, 40).isSamePosition(partner.getRespawnConfig()) ? ", donné absente" : "");
			com.ajustor.hearthborn.social.SharedRespawn.join(s, partner);
			out.append(at(level, 40).isSamePosition(partner.getRespawnConfig()) ? ", reçu à sa venue" : ", pas reçu");
			return out.toString();
		} finally {
			s.getPlayerList().getPlayers().remove(partner);
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				context.waitForScreen(EditorScreen.class);
				context.setScreen(() -> null);
				server.runCommand("time set noon");
				server.runCommand("tp @a 0.5 -60 0.5 0 10");
				server.runOnServer(s -> {
					spawn(s.overworld(), "Anne", Sex.FEMALE, -1);
					spawn(s.overworld(), "Yves", Sex.MALE, 1);
				});
				context.waitTicks(5);

				// L'adaptateur : la classe du PNJ n'implémente pas l'interface.
				check(server.computeOnServer(s -> !(named(s, "Anne") instanceof HearthbornHuman)
						&& Humans.of(named(s, "Anne")).isPresent()), "Pas d'humain par adaptateur");
				// Son génome dès son apparition, sans attendre une demande.
				check(server.computeOnServer(s -> human(s, "Yves").genome() != null), "Pas de génome à l'apparition");

				// Le mod décide du mariage : Hearthborn l'inscrit, étapes comprises, sans demander.
				check(server.computeOnServer(s -> HearthbornApi.get().record(human(s, "Anne"), human(s, "Yves"), Request.MARRY)),
						"Mariage non inscrit");
				check(server.computeOnServer(s -> Relations.tree(s).married(named(s, "Anne").getUUID(), named(s, "Yves").getUUID())),
						"Pas mariés dans l'arbre");
				check(server.computeOnServer(s -> HearthbornApi.get().record(human(s, "Anne"), human(s, "Yves"), Request.ENGAGE)),
						"Une étape déjà franchie doit être acquise");

				// La grossesse est menée par le mod : conception, puis naissance d'un enfant du mod.
				server.runOnServer(s -> HearthbornApi.get().conceive(human(s, "Anne"), human(s, "Yves")));
				check(server.computeOnServer(s -> named(s, "Anne").hasAttached(HbAttachments.CONCEIVED)), "Génome non gardé");
				String born = server.computeOnServer(s -> {
					Townsfolk baby = spawn(s.overworld(), "Lou", Sex.FEMALE, 0);
					var genome = HearthbornApi.get().born(Humans.of(baby).orElseThrow(), human(s, "Anne"));
					List<UUID> parents = Relations.tree(s).parents(baby.getUUID());
					return (genome.equals(Humans.of(baby).orElseThrow().genome()) ? "génome " : "") + parents.size()
							+ (parents.contains(named(s, "Yves").getUUID()) ? " père" : "")
							+ (named(s, "Anne").hasAttached(HbAttachments.CONCEIVED) ? " reste" : "");
				});
				check(born.equals("génome 2 père"), "Naissance : " + born);

				// Les règles de Hearthborn restent : la fille et le père sont trop proches.
				check(server.computeOnServer(s -> HearthbornApi.get().refusal(human(s, "Lou"), human(s, "Yves"), Request.COURT)
						.isPresent()), "Père et fille acceptés");

				// Le skin génétique, posé sur le modèle propre du mod.
				context.waitTicks(10);
				connection.waitForClientboundPackets();
				check(context.computeOnClient(mc -> mc.level.getEntitiesOfClass(Townsfolk.class, new AABB(-10, -64, -10, 10, 0, 10))
						.stream().allMatch(t -> HearthbornClientApi.skin(t).isPresent())), "Pas de skin génétique côté client");
				context.takeScreenshot("mirror_townsfolk");

				// Mort pour de bon : le couple est défait.
				server.runOnServer(s -> named(s, "Yves").kill(s.overworld()));
				context.waitTicks(2);
				check(server.computeOnServer(s -> Relations.tree(s).stage(named(s, "Anne").getUUID())) == Person.Stage.NONE,
						"Veuve encore mariée");

				// Deux joueurs mariés partagent leur point de réapparition.
				String respawn = server.computeOnServer(MirrorTest::sharedRespawn);
				check(respawn.equals("seul, partagé, pas renvoyé, reçu à sa venue"), "Réapparition : " + respawn);
			}
		}
	}
}
