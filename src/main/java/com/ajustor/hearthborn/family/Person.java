package com.ajustor.hearthborn.family;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Une personne de l'arbre : un joueur ou un humain PNJ, retenu par son UUID même s'il n'est plus là (déconnecté, mort
 * pour de bon). Ses parents (zéro, un ou deux ; adoptifs si {@code adopted}), son ou sa partenaire et où en est leur
 * relation.
 */
public record Person(UUID id, String name, List<UUID> parents, boolean adopted, Optional<UUID> partner, Stage stage) {
	/** Où en est un couple : chaque étape demande l'accord des deux. */
	public enum Stage {
		NONE, COURTING, ENGAGED, MARRIED;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		/** L'étape à laquelle on demande de passer à celle-ci. */
		public Stage previous() {
			return this == NONE ? NONE : values()[ordinal() - 1];
		}
	}

	public Person {
		parents = List.copyOf(parents);
		if (parents.size() > 2) {
			throw new IllegalArgumentException("Deux parents au plus");
		}
		if (partner.isEmpty()) {
			stage = Stage.NONE;
		}
	}

	public static Person named(UUID id, String name) {
		return new Person(id, name, List.of(), false, Optional.empty(), Stage.NONE);
	}

	public Person withName(String name) {
		return new Person(id, name, parents, adopted, partner, stage);
	}

	public Person withParents(List<UUID> parents, boolean adopted) {
		return new Person(id, name, parents, adopted, partner, stage);
	}

	public Person withPartner(Optional<UUID> partner, Stage stage) {
		return new Person(id, name, parents, adopted, partner, stage);
	}
}
