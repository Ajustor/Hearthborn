package com.ajustor.hearthborn.api.family;

/** Ce qu'un humain demande à un autre : chaque étape d'un couple, puis un enfant. */
public enum Request {
	/** Se fréquenter (bouquet). */
	COURT,
	/** Se fiancer (bague de fiançailles). */
	ENGAGE,
	/** Se marier (alliance). */
	MARRY,
	/** Avoir un enfant (un couple, marié ou non). */
	CHILD;

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}
}
