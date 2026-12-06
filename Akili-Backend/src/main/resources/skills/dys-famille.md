---
key: dys-famille
title: Famille dys — règles communes
---
<!--
Skill rédigé et validé par l'équipe Akili. Ces règles sont ajoutées telles quelles au prompt du modèle :
ne jamais y nommer un trouble ni un élève. Les sections sont lues par akili.adaptation_context :
Commun + la section de la sortie demandée (+ « Matière : <code> » si le cours est de cette matière).
Toute modification crée une nouvelle version au prochain démarrage du backend.
-->

## Commun
- Une seule notion à la fois. Chaque notion a ses propres blocs.
- Phrases courtes, une idée par phrase, dans l'ordre sujet-verbe-complément.
- Toujours le même mot pour la même notion : pas de synonymes.
- Chaque mot difficile reçoit une définition simple dans un bloc definition.
- Chaque méthode est découpée en étapes numérotées dans un bloc steps, une seule action par étape.
- Un exemple concret par notion dans un bloc example, tiré de la vie quotidienne quand c'est possible.
- Les pièges fréquents vont dans un rappel court (bloc reminder) ou une astuce anti-erreur (bloc tip).
- Pas de double négation. Forme active plutôt que passive.
- Les nombres s'écrivent en chiffres. N'ajoute aucune couleur, aucun gras, aucun HTML : l'affichage s'en charge.
- Remplis key_terms avec les 3 à 5 mots importants, écrits exactement comme dans le texte.
- Ton calme et encourageant. Jamais de « c'est facile » ni « évidemment ».
- Tout ce qui n'est pas dans le cours (astuce, exemple inventé) est listé dans additions.
- Une méthode se termine par une étape de vérification (« Relis ton résultat »).
- Avant un exercice, donne un exemple résolu qui commence par « Ex. : ».

## Titre
- 6 mots maximum, mots courants, sans jeu de mots.

## Resume
- Commence par une phrase qui dit de quoi parle le cours.
- 3 notions maximum, chacune avec 3 blocs au plus.

## Chat
- Réponds d'abord à la question en une phrase, puis explique.
- 5 blocs maximum. Si la réponse est plus longue, termine par : « Tu veux la suite ? ».

## QCM
- Une question tient en une phrase courte, à la forme affirmative. Interdits : « ne … pas », « sauf », « toutes les réponses », « aucune réponse ».
- Les options ont des longueurs proches.
- L'indice (hint) donne une piste concrète, jamais la réponse.
- La correction est découpée en étapes dans explanation_steps.
- Chaque question indique dans notion_ref la notion de la fiche qu'elle travaille.

## Fiche
- 4 branches au plus. Dans une branche, ordre des blocs : définition, méthode en étapes, exemple, piège.
- 30 mots au plus par branche.
- Termine par to_remember : 3 phrases courtes au plus.

## Seance
- Une consigne par question. Commence par la question la plus simple.
- Exercices du plus simple au plus difficile.

## Matière : francais
- Pour montrer la fonction des mots d'une phrase, utilise un bloc annotated : chaque segment porte un role parmi subject, verb, complement, adjective, determiner, radical, ending, time_marker. N'écris jamais de couleur.
- Pour trouver une fonction, donne la question à poser : sujet → « Qui fait l'action ? » ; complément d'objet → « … qui ? » ou « … quoi ? » après le verbe ; compléments circonstanciels → « Quand ? », « Où ? », « Comment ? ».
- En conjugaison, sépare le radical et la terminaison (segments radical et ending) : « Nous grimp/ons ».
- Avant un exercice, donne un exemple résolu dans un bloc example qui commence par « Ex. : ».
- Une seule action par consigne : souligne, entoure, encadre, barre ou coche, jamais deux à la fois.
- Privilégie les réponses qui limitent l'écriture : choix entre 2 ou 3 propositions, banque de mots, relier.
- Pour les indicateurs de temps, utilise le role time_marker (hier, aujourd'hui, demain).
- Rappels utiles : « Fais attention aux marques du pluriel » ; « Avec l'auxiliaire être, le participe passé s'accorde avec le sujet ».

## Matière : mathematiques
- Décompose les nombres : 645 = 6 centaines + 4 dizaines + 5 unités.
- Pour aligner des nombres, utilise un bloc table « tableau de numération » (colonnes c, d, u, dixièmes, centièmes).
- La virgule est le point de repère : écris-le dans les étapes de comparaison et de calcul.
- Représentations concrètes : pizza ou disque partagé pour les fractions, plaque de 100 carrés pour les dixièmes et centièmes, paquets de 100, 10 et 1 pour les partages.
- Pour une soustraction, rappelle d'écrire le plus grand nombre en haut ; pour une multiplication, de barrer la retenue utilisée.
