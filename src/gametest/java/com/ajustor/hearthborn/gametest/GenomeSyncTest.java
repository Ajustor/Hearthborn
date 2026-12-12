package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.client.hud.GenomeDebugHud;
import com.ajustor.hearthborn.genetics.Genome;
import com.ajustor.hearthborn.registry.HbAttachments;
import com.ajustor.hearthborn.registry.HbGenes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.server.level.ServerPlayer;

/**
 * Jalon 1 : le joueur reçoit un génome à sa venue, le client le reçoit à l'identique, et il survit à une
 * déconnexion (on quitte le monde puis on le rouvre).
 */
public class GenomeSyncTest implements FabricClientGameTest {
	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static Genome serverGenome(TestServerContext server) {
		return server.computeOnServer(s -> player(s).getAttached(HbAttachments.GENOME));
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		Genome first;
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			context.waitForScreen(com.ajustor.hearthborn.client.screen.EditorScreen.class);
			context.setScreen(() -> null);
			context.waitTicks(10);
			first = serverGenome(world.getServer());
			check(first != null, "Pas de génome côté serveur à la venue du joueur");
			check(first.values().size() == HbGenes.REGISTRY.all().size(), "Génome incomplet : " + first);
			Genome client = context.computeOnClient(mc -> mc.player.getAttached(HbAttachments.GENOME));
			check(first.equals(client), "Le client n'a pas reçu le même génome : " + client);

			context.runOnClient(mc -> GenomeDebugHud.setVisible(true));
			context.waitTicks(2);
			context.takeScreenshot("genome_debug");
			context.runOnClient(mc -> GenomeDebugHud.setVisible(false));
		}
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(10);
			Genome reloaded = serverGenome(world.getServer());
			check(first.equals(reloaded), "Le génome a changé après déconnexion : " + reloaded);
			Genome client = context.computeOnClient(mc -> mc.player.getAttached(HbAttachments.GENOME));
			check(first.equals(client), "Le client ne voit plus le même génome : " + client);
		}
	}
}
