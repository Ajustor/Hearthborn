package com.ajustor.hearthborn.api.family;

/** La réponse d'un humain à une {@link Request}. */
public enum Consent {
	ACCEPT,
	REFUSE,
	/** Demander à la personne (un joueur : boutons dans le chat). Un PNJ qui répond ainsi refuse. */
	ASK
}
