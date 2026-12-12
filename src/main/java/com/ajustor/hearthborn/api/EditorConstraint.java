package com.ajustor.hearthborn.api;

import com.ajustor.hearthborn.api.race.Race;
import com.ajustor.hearthborn.genetics.Genome;

import java.util.Optional;

/**
 * Restreint les valeurs d'un gène continu, selon le reste du génome (la race, un autre gène...). Appliquée dans
 * l'éditeur (les curseurs ne vont pas au-delà), par le serveur quand il reçoit l'éditeur, et à chaque génome créé
 * ou hérité. S'ajoute aux bornes des races. Doit donner la même réponse côté client et côté serveur.
 */
@FunctionalInterface
public interface EditorConstraint {
	Optional<Race.Range> bounds(Genome genome, String gene);
}
