package com.ajustor.hearthborn.family;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * L'arbre généalogique du monde : les personnes, leurs parents et leurs couples. Java pur ; le monde le garde dans
 * ses données ({@code FamilyData}). Les règles : une seule relation à la fois, chaque étape suit la précédente, et pas
 * de couple entre parents proches (parent et enfant, frères et sœurs, demi-frères et demi-sœurs ; les conjoints ne
 * comptent pas comme parents).
 */
public final class FamilyTree {
	/** Pourquoi une étape est refusée (ou {@link #OK}). */
	public enum Refusal {
		OK, SELF, CLOSE_KIN, TAKEN, WRONG_STAGE, NOT_PARTNERS
	}

	private final Map<UUID, Person> people = new LinkedHashMap<>();

	public FamilyTree() {
	}

	public FamilyTree(Collection<Person> people) {
		people.forEach(p -> this.people.put(p.id(), p));
	}

	public Collection<Person> people() {
		return List.copyOf(people.values());
	}

	public Optional<Person> get(UUID id) {
		return Optional.ofNullable(people.get(id));
	}

	/** La personne, ajoutée si besoin ; son nom est mis à jour (un joueur peut changer de pseudo). */
	public Person ensure(UUID id, String name) {
		Person person = people.get(id);
		if (person == null) {
			person = Person.named(id, name);
		} else if (!person.name().equals(name) && !name.isEmpty()) {
			person = person.withName(name);
		} else {
			return person;
		}
		people.put(id, person);
		return person;
	}

	public List<UUID> parents(UUID id) {
		return get(id).map(Person::parents).orElse(List.of());
	}

	public List<Person> children(UUID id) {
		return people.values().stream().filter(p -> p.parents().contains(id)).toList();
	}

	public Optional<UUID> partner(UUID id) {
		return get(id).flatMap(Person::partner);
	}

	public Person.Stage stage(UUID id) {
		return get(id).map(Person::stage).orElse(Person.Stage.NONE);
	}

	public boolean married(UUID a, UUID b) {
		return partner(a).equals(Optional.of(b)) && stage(a) == Person.Stage.MARRIED;
	}

	/** Parent et enfant, ou un parent en commun (frères, sœurs, demi). */
	public boolean closeKin(UUID a, UUID b) {
		List<UUID> pa = parents(a);
		List<UUID> pb = parents(b);
		if (pa.contains(b) || pb.contains(a)) {
			return true;
		}
		Set<UUID> shared = new HashSet<>(pa);
		shared.retainAll(pb);
		return !shared.isEmpty();
	}

	/** Peut-on demander à {@code b} de passer à l'étape {@code to} avec {@code a} ? */
	public Refusal check(UUID a, UUID b, Person.Stage to) {
		if (a.equals(b)) {
			return Refusal.SELF;
		}
		if (closeKin(a, b)) {
			return Refusal.CLOSE_KIN;
		}
		Person.Stage from = to.previous();
		if (from == Person.Stage.NONE) {
			// Une nouvelle relation : chacun doit être libre.
			if (partner(a).isPresent() || partner(b).isPresent()) {
				return partner(a).equals(Optional.of(b)) ? Refusal.WRONG_STAGE : Refusal.TAKEN;
			}
			return Refusal.OK;
		}
		if (!partner(a).equals(Optional.of(b)) || !partner(b).equals(Optional.of(a))) {
			return Refusal.NOT_PARTNERS;
		}
		return stage(a) == from ? Refusal.OK : Refusal.WRONG_STAGE;
	}

	/** Passe le couple à l'étape {@code to}, si {@link #check} l'accepte. */
	public Refusal advance(UUID a, UUID b, Person.Stage to) {
		Refusal refusal = check(a, b, to);
		if (refusal == Refusal.OK) {
			people.put(a, people.get(a).withPartner(Optional.of(b), to));
			people.put(b, people.get(b).withPartner(Optional.of(a), to));
		}
		return refusal;
	}

	/** Met fin à la relation de {@code a} (divorce, ou fin de fréquentation) ; rend l'ancien partenaire. */
	public Optional<UUID> separate(UUID a) {
		Optional<UUID> partner = partner(a);
		people.computeIfPresent(a, (id, p) -> p.withPartner(Optional.empty(), Person.Stage.NONE));
		partner.ifPresent(b -> people.computeIfPresent(b, (id, p) -> p.withPartner(Optional.empty(), Person.Stage.NONE)));
		return partner;
	}

	/** Une naissance ou une adoption : l'enfant et ses parents (un ou deux). */
	public Person addChild(UUID child, String name, List<UUID> parents, boolean adopted) {
		Person person = people.getOrDefault(child, Person.named(child, name)).withName(name)
				.withParents(parents, adopted);
		people.put(child, person);
		return person;
	}

	/** Les descendants de {@code id} sur {@code generations} générations, dans l'ordre (enfants, petits-enfants...). */
	public List<List<Person>> descendants(UUID id, int generations) {
		List<List<Person>> out = new ArrayList<>();
		List<UUID> current = List.of(id);
		for (int i = 0; i < generations; i++) {
			List<Person> next = current.stream().flatMap(c -> children(c).stream()).distinct().toList();
			if (next.isEmpty()) {
				break;
			}
			out.add(next);
			current = next.stream().map(Person::id).toList();
		}
		return out;
	}
}
