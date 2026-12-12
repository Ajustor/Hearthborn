package com.ajustor.hearthborn.api.event;

import com.ajustor.hearthborn.api.HearthbornHuman;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/** Les événements de Hearthborn, côté serveur. */
public final class HearthbornEvents {
	/** L'apparence ou le génome d'un humain a changé (éditeur, changement de race, commande). */
	public static final Event<LookChanged> LOOK_CHANGED = EventFactory.createArrayBacked(LookChanged.class,
			listeners -> human -> {
				for (LookChanged listener : listeners) {
					listener.onLookChanged(human);
				}
			});

	/** Un enfant de Hearthborn atteint l'âge adulte. */
	public static final Event<CameOfAge> CAME_OF_AGE = EventFactory.createArrayBacked(CameOfAge.class,
			listeners -> human -> {
				for (CameOfAge listener : listeners) {
					listener.onCameOfAge(human);
				}
			});

	/** Un enfant est né (ou a été adopté : {@code adopted}), ses parents présents à côté. */
	public static final Event<ChildBorn> CHILD_BORN = EventFactory.createArrayBacked(ChildBorn.class,
			listeners -> (child, parents, adopted) -> {
				for (ChildBorn listener : listeners) {
					listener.onChildBorn(child, parents, adopted);
				}
			});

	/** Deux humains ont franchi une étape (fréquentation, fiançailles, mariage). */
	public static final Event<Advanced> RELATION_ADVANCED = EventFactory.createArrayBacked(Advanced.class,
			listeners -> (a, b, request) -> {
				for (Advanced listener : listeners) {
					listener.onAdvanced(a, b, request);
				}
			});

	private HearthbornEvents() {
	}

	@FunctionalInterface
	public interface ChildBorn {
		void onChildBorn(HearthbornHuman child, java.util.List<HearthbornHuman> parents, boolean adopted);
	}

	@FunctionalInterface
	public interface Advanced {
		void onAdvanced(HearthbornHuman a, HearthbornHuman b, com.ajustor.hearthborn.api.family.Request request);
	}

	@FunctionalInterface
	/** Un enfant devient adulte. */
	public interface CameOfAge {
		void onCameOfAge(HearthbornHuman human);
	}

	public interface LookChanged {
		void onLookChanged(HearthbornHuman human);
	}
}
