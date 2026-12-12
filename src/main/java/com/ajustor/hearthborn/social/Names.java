package com.ajustor.hearthborn.social;

import com.ajustor.hearthborn.api.Sex;
import net.minecraft.util.RandomSource;

import java.util.List;

/** Les prénoms que se donnent les familles de PNJ (un joueur choisit celui de son bébé). */
public final class Names {
	public static final List<String> FEMALE = List.of("Alba", "Aline", "Ambre", "Anna", "Bérénice", "Brune", "Capucine",
			"Céleste", "Clara", "Daphné", "Edith", "Elena", "Elise", "Emma", "Flora", "Gaëlle", "Hélène", "Iris", "Jeanne",
			"Joséphine", "Léa", "Liv", "Lou", "Lucie", "Maëlle", "Margot", "Maya", "Nina", "Noémie", "Olivia", "Rose",
			"Salomé", "Solène", "Thaïs", "Victoire", "Zoé");
	public static final List<String> MALE = List.of("Adam", "Aloïs", "Anatole", "Arthur", "Basile", "Bastien", "Camille",
			"Côme", "Elias", "Émile", "Ernest", "Félix", "Gabin", "Gaspard", "Hugo", "Isaac", "Jules", "Léon", "Lucas",
			"Malo", "Marius", "Martin", "Nathan", "Noé", "Oscar", "Paul", "Raphaël", "Robin", "Sacha", "Simon", "Tom",
			"Valentin", "Victor", "Yann");

	private Names() {
	}

	public static String random(Sex sex, RandomSource random) {
		List<String> names = sex == Sex.FEMALE ? FEMALE : MALE;
		return names.get(random.nextInt(names.size()));
	}
}
