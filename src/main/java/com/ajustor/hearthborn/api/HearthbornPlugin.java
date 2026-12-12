package com.ajustor.hearthborn.api;

/**
 * Le point d'entrée d'un mod compagnon. Déclaré dans son {@code fabric.mod.json} :
 * <pre>{@code "entrypoints": { "hearthborn": ["mon.mod.MonPluginHearthborn"] }}</pre>
 * Appelé une fois au démarrage, côté client comme côté serveur, si Hearthborn est installé.
 */
public interface HearthbornPlugin {
	void register(HearthbornRegistrar registrar);
}
