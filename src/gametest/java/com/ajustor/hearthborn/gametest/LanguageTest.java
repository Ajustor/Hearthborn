package com.ajustor.hearthborn.gametest;

import com.ajustor.hearthborn.client.config.ClientConfig;
import com.ajustor.hearthborn.client.config.ModLanguage;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.resources.language.I18n;

/** La langue du mod se règle à part de celle du jeu : « fr » et « en » l'imposent, « auto » suit le jeu. */
public class LanguageTest implements FabricClientGameTest {
	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static String save(ClientGameTestContext context, String language) {
		return context.computeOnClient(mc -> {
			ClientConfig.get().language = language;
			ModLanguage.apply();
			return I18n.get("hearthborn.editor.save");
		});
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		String previous = context.computeOnClient(mc -> ClientConfig.get().language);
		try {
			check("Valider".equals(save(context, "fr")), "Le mod n'est pas en français");
			check("Save".equals(save(context, "en")), "Le mod n'est pas en anglais");
			// Le jeu de test est en anglais : « auto » suit.
			check("Save".equals(save(context, "auto")), "« auto » ne suit pas la langue du jeu");
		} finally {
			context.runOnClient(mc -> {
				ClientConfig.get().language = previous;
				ModLanguage.apply();
			});
		}
	}
}
