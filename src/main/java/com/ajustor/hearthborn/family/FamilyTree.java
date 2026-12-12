package com.ajustor.hearthborn.family;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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
		OK, SELF, CLOSE_KIN, KIN, TAKEN, WRONG_STAGE, NOT_PARTNERS
	}

	/** Au-delà de ce nombre de générations, une ascendance (corrompue ou bouclée) est coupée. */
	private static final int MAX_DEPTH = 64;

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

	/** En couple ensemble, à n'importe quelle étape (fréquentation, fiançailles, mariage). */
	public boolean together(UUID a, UUID b) {
		return partner(a).equals(Optional.of(b)) && partner(b).equals(Optional.of(a)) && stage(a) != Person.Stage.NONE;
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

	/** Les parents biologiques : aucun pour un enfant adopté (ses parents adoptifs ne lui ont rien transmis). */
	private List<UUID> biologicalParents(UUID id) {
		Person person = people.get(id);
		return person == null || person.adopted() ? List.of() : person.parents();
	}

	/**
	 * Le coefficient de parenté de Malécot : la probabilité qu'un allèle tiré chez {@code a} et un allèle tiré chez
	 * {@code b} soient identiques par descendance. 1/4 entre parent et enfant ou frères et sœurs, 1/8 entre demi-frères,
	 * 1/16 entre cousins germains ; 0 sans ancêtre commun connu. C'est aussi le coefficient de consanguinité de leur
	 * enfant. Les liens d'adoption n'y comptent pas.
	 */
	public double kinship(UUID a, UUID b) {
		return kinship(a, b, new HashMap<>(), new HashMap<>(), 0);
	}

	/** La consanguinité de {@code id} : la parenté de ses deux parents biologiques. */
	public double inbreeding(UUID id) {
		List<UUID> parents = biologicalParents(id);
		return parents.size() == 2 ? kinship(parents.get(0), parents.get(1)) : 0;
	}

	private double kinship(UUID a, UUID b, Map<List<UUID>, Double> memo, Map<UUID, Integer> depths, int level) {
		if (level > MAX_DEPTH) {
			return 0;
		}
		List<UUID> key = a.compareTo(b) <= 0 ? List.of(a, b) : List.of(b, a);
		Double known = memo.get(key);
		if (known != null) {
			return known;
		}
		double value;
		if (a.equals(b)) {
			List<UUID> parents = biologicalParents(a);
			double inbred = parents.size() == 2 ? kinship(parents.get(0), parents.get(1), memo, depths, level + 1) : 0;
			value = (1 + inbred) / 2;
		} else {
			// On remonte par le plus jeune des deux : un ancêtre est toujours d'une génération plus ancienne que ses
			// descendants, donc on ne remonte jamais par un ancêtre de l'autre.
			UUID young = depth(a, depths, new HashSet<>()) >= depth(b, depths, new HashSet<>()) ? a : b;
			UUID other = young.equals(a) ? b : a;
			double sum = 0;
			for (UUID parent : biologicalParents(young)) {
				sum += kinship(parent, other, memo, depths, level + 1);
			}
			// Un parent inconnu est un fondateur : sans parenté avec personne.
			value = sum / 2;
		}
		memo.put(key, value);
		return value;
	}

	/** La génération : 0 sans parents biologiques connus, sinon un de plus que le plus récent des parents. */
	private int depth(UUID id, Map<UUID, Integer> depths, Set<UUID> visiting) {
		Integer known = depths.get(id);
		if (known != null) {
			return known;
		}
		if (!visiting.add(id) || visiting.size() > MAX_DEPTH) {
			return 0;
		}
		int depth = 0;
		for (UUID parent : biologicalParents(id)) {
			depth = Math.max(depth, depth(parent, depths, visiting) + 1);
		}
		visiting.remove(id);
		depths.put(id, depth);
		return depth;
	}

	/** Peut-on demander à {@code b} de passer à l'étape {@code to} avec {@code a} ? (seule la famille proche est exclue) */
	public Refusal check(UUID a, UUID b, Person.Stage to) {
		return check(a, b, to, Double.POSITIVE_INFINITY);
	}

	/**
	 * Peut-on demander à {@code b} de passer à l'étape {@code to} avec {@code a} ? Une nouvelle relation est aussi
	 * refusée quand leur parenté atteint {@code maxKinship} (1/16 : cousins germains exclus).
	 */
	public Refusal check(UUID a, UUID b, Person.Stage to, double maxKinship) {
		if (a.equals(b)) {
			return Refusal.SELF;
		}
		if (closeKin(a, b)) {
			return Refusal.CLOSE_KIN;
		}
		if (to.previous() == Person.Stage.NONE && kinship(a, b) >= maxKinship - 1e-9) {
			return Refusal.KIN;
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
		return advance(a, b, to, Double.POSITIVE_INFINITY);
	}

	public Refusal advance(UUID a, UUID b, Person.Stage to, double maxKinship) {
		Refusal refusal = check(a, b, to, maxKinship);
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

	/** Les ascendants de {@code id} sur {@code generations} générations (parents, grands-parents...), adoption comprise. */
	public Set<UUID> ancestors(UUID id, int generations) {
		Set<UUID> out = new LinkedHashSet<>();
		List<UUID> current = List.of(id);
		for (int i = 0; i < generations && !current.isEmpty(); i++) {
			List<UUID> next = current.stream().flatMap(c -> parents(c).stream()).filter(out::add).toList();
			current = next;
		}
		return out;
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
