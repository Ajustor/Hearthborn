# Journal des versions

## 0.1.0 — 2026-12-12

Première version, pour Minecraft 26.3 (Fabric). API `hearthborn-api` 0.1.0.

### Nouveautés

- Éditeur de personnage à la première connexion (puis miroir ou touche `H`) : sexe, carrure, poitrine réglable pour
  tous les corps, taille, peau, cheveux, yeux, visage, coupe, pilosité, tenue
- Un génome visible hérité des deux parents : mélange et mutation pour les traits continus, Mendel pour les traits rares
- Les couples : bouquet, bague de fiançailles, alliance, papiers de divorce ; tout couple peut avoir un enfant
- Neuf jours de grossesse avec ventre, effets quotidiens et envies ; naissance, prénom, adoption
- Les enfants grandissent, suivent leurs parents et aident au foyer (récolte, bois, pêche, mine, garde) jusqu'au coffre
  du foyer
- Les enfants adultes se marient entre eux, d'eux-mêmes ou par un mariage arrangé ; générations successives
- La parenté calculée sur l'arbre : les proches ne peuvent pas se marier, la consanguinité fait ressortir les récessifs
- Réglages serveur (config/hearthborn.json), réglages client (Mod Menu), français et anglais
- API publique : gènes, races (code ou data packs), parties du corps, couches de texture, contraintes de l'éditeur,
  événements, PNJ humains, choix de l'entité qui naît
