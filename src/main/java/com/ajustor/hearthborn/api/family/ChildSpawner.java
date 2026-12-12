package com.ajustor.hearthborn.api.family;

import com.ajustor.hearthborn.api.HearthbornHuman;
import com.ajustor.hearthborn.api.Sex;
import com.ajustor.hearthborn.genetics.Genome;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Décide quelle entité naît (un villageois MineCities dès qu'un parent en est un, un compagnon Mushoku...). Hearthborn
 * essaie les spawners des mods compagnons dans l'ordre ; si aucun ne fait naître l'enfant, c'est un enfant Hearthborn.
 * L'entité rendue doit être un {@link HearthbornHuman} : Hearthborn lui donne ensuite son génome et son nom.
 */
@FunctionalInterface
public interface ChildSpawner {
	/**
	 * @param parents les parents présents (un ou deux ; un parent absent, déconnecté par exemple, n'y est pas)
	 * @return l'enfant créé et ajouté au monde, ou rien pour laisser faire un autre spawner
	 */
	Optional<HearthbornHuman> spawn(ServerLevel level, Vec3 pos, List<HearthbornHuman> parents, Genome genome, Sex sex,
			String name);
}
