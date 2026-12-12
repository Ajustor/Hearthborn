package com.ajustor.hearthborn.appearance;

/** Le sexe choisi pour le corps : il décide du modèle (bras fins, poitrine) et de qui porte l'enfant. */
public enum Sex {
	FEMALE, MALE;

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public static Sex byId(String id) {
		return "male".equals(id) ? MALE : FEMALE;
	}
}
