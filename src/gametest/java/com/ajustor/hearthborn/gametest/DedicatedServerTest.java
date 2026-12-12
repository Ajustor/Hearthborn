package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.api.Appearance;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.client.screen.EditorScreen;
import com.ajustor.hearthborn.genetics.BaseGenes;
import com.ajustor.hearthborn.network.HbNetwork;
import com.ajustor.hearthborn.registry.HbAttachments;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/**
 * Sur un serveur dédié, les paquets passent vraiment par le réseau : la demande d'éditeur arrive au client, la
 * sauvegarde arrive au serveur, et un identifiant de couche forgé est effacé avant d'être rediffusé.
 */
public class DedicatedServerTest implements FabricClientGameTest {
	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				// OpenEditor, envoyé par le serveur à la première venue.
				context.waitForScreen(EditorScreen.class);
				server.runCommand("time set noon");
				server.runCommand("tp @a 0 -60 0 0 0");

				Appearance sent = new Appearance(Sex.MALE, 1.0, 0.5, 0.8, "bad id!", "", "hearthborn:noble", false, false);
				context.runOnClient(mc -> ClientPlayNetworking.send(new HbNetwork.SaveCharacter(sent,
						Map.of(BaseGenes.BUILD, 1.0, BaseGenes.MELANIN, 0.5), "hearthborn:human")));
				context.setScreen(() -> null);
				connection.waitForServerboundPackets();
				context.waitTicks(10);
				connection.waitForClientboundPackets();

				Appearance stored = server.computeOnServer(s -> player(s).getAttached(HbAttachments.APPEARANCE));
				check(stored != null && stored.customized(), "Apparence non reçue par le serveur : " + stored);
				check(stored.hair().isEmpty(), "Identifiant de couche forgé gardé : " + stored.hair());
				check(Math.abs(stored.chest() - 0.8) < 1e-9, "Poitrine non reçue : " + stored);
				Appearance seen = context.computeOnClient(mc -> mc.player.getAttached(HbAttachments.APPEARANCE));
				check(stored.equals(seen), "Le client ne voit pas ce que le serveur a gardé : " + seen);

				// Corps masculin avec poitrine, carrure maximale : nu, puis sous un plastron.
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(10);
				context.takeScreenshot("dedicated_wide_chest");
				server.runCommand("item replace entity @a armor.chest with minecraft:iron_chestplate");
				context.waitTicks(10);
				context.takeScreenshot("dedicated_wide_armor");
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			}
		}
	}
}
