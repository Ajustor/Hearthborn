package com.ajustor.hearthborn.api.family;

/** La réponse d'un humain à une {@link Request}. */
public enum Consent {
	ACCEPT,
	REFUSE,
	/**
	 * Demander à un joueur : la personne elle-même si c'en est un, sinon un joueur de sa famille connecté (un parent,
	 * puis un grand-parent). S'il n'y en a aucun, l'humain accepte : un PNJ qui veut décider seul répond
	 * {@link #ACCEPT} ou {@link #REFUSE}.
	 */
	ASK
}
