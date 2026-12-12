package com.ajustor.hearthborn.api.event;

import com.ajustor.hearthborn.api.HearthbornHuman;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/** Les événements de Hearthborn, côté serveur. Naissance, mariage et passage à l'âge adulte viendront avec les familles. */
public final class HearthbornEvents {
	/** L'apparence ou le génome d'un humain a changé (éditeur, changement de race, commande). */
	public static final Event<LookChanged> LOOK_CHANGED = EventFactory.createArrayBacked(LookChanged.class,
			listeners -> human -> {
				for (LookChanged listener : listeners) {
					listener.onLookChanged(human);
				}
			});

	private HearthbornEvents() {
	}

	@FunctionalInterface
	public interface LookChanged {
		void onLookChanged(HearthbornHuman human);
	}
}
