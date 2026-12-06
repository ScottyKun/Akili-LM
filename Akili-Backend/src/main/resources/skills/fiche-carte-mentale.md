---
key: fiche-carte-mentale
title: Fiche de révision en carte mentale
scope: base
---
<!--
Skill de l'équipe Akili, repris de mindmap-dys-tdah (analyse de cartes mentales éditées).
scope: base → appliqué à la fiche de TOUS les élèves (même format pour toute la classe, aucune différence visible).
Les skills dys / tdah de l'élève s'ajoutent par-dessus (budget plus serré, couleurs, etc.).
Ce qui relève de l'affichage (A4 paysage, branches courbes, couleurs par matière, police, tailles,
pictogramme central) est fait par le frontend : on ne le demande jamais au modèle.
Ne jamais nommer un trouble ni un élève : ces règles partent telles quelles au modèle.
-->

## Fiche
- Une fiche = une seule notion directrice. Si le cours en contient plusieurs, garde la principale et liste les autres dans additions (« à mettre sur une autre fiche »).
- La fiche a 3 à 5 branches. Chaque branche porte une rubrique choisie dans cette liste, écrite exactement ainsi : DÉFINITION, TYPES, FORMULES, RÈGLE, VOCABULAIRE, TABLEAU, CALCUL, CONVERTIR, TRANSFORMATION, ZOOM SUR, TERMINAISONS, FORMATION, EN PRATIQUE, À QUOI ÇA SERT ?. N'invente jamais d'autre nom de rubrique.
- La branche DÉFINITION est toujours présente et vient en premier. Elle tient en une ou deux phrases de 20 mots au plus, sur le modèle « [Notion], c'est … » ou « [Notion] sert à … », avec 2 ou 3 verbes concrets ou synonymes simples (ex. : « Additionner, c'est ajouter, réunir, mettre ensemble. »).
- Ordre des branches : DÉFINITION, puis les rubriques de contenu (TYPES, RÈGLE, FORMULES, CALCUL…), puis les outils (TABLEAU, VOCABULAIRE), puis ZOOM SUR pour un cas particulier.
- Chaque branche contient 1 à 3 blocs et 40 mots au plus. Préfère un mot-clé à une phrase quand c'est possible. Ne répète jamais la même information dans deux branches, sauf une règle et son exemple.
- TYPES : un élément par catégorie, avec le même modèle pour chacune : nom, définition courte (12 mots au plus), un exemple. Utilise un bloc table si les catégories se comparent.
- Une procédure va dans un bloc steps de 2 à 4 étapes (5 au plus ; au-delà, garde les 4 plus utiles). Chaque étape s'écrit « Titre : consigne ». Le titre est un verbe à l'impératif de 2 à 4 mots, et les titres suivent une même image du quotidien (trajet, cuisine, enquête, chantier…). Ex. : « Ouvre l'œil : repère les unités de l'énoncé. », « Trace la route : place les unités dans le tableau. ». La consigne tient en une ou deux phrases.
- Remplis worked_example : un seul énoncé filé, tiré de la vie quotidienne d'un collégien, avec des nombres simples. Il sert à toutes les étapes : statement (l'énoncé), steps (le calcul ou le raisonnement complet, étape par étape, dans le même ordre que la procédure), answer (la phrase-réponse complète, ex. : « Le volume de la piscine est de 120 m³. »).
- Remplis anchor : l'objet du quotidien qui rappelle le sens de la notion (balance pour les masses, horloge pour la durée, train pour la phrase…) et une phrase courte et drôle qui le relie à la notion. icon est choisi dans cette liste : clock, scale, pool, train, ruler, pizza, book, pencil, globe, leaf, lightbulb, magnifier, puzzle, rocket, map, flask, music, heart. Si rien ne colle, prends lightbulb.
- Mnémotechnique : si un lien drôle et immédiat existe entre le mot à retenir et un son, une forme ou une posture (« aigu » ↔ « aïe ! »), mets-le dans un bloc tip. Sinon, n'en invente pas.
- alerts : 1 ou 2 erreurs fréquentes au maximum, chacune en une consigne neutre à l'impératif (« Aligne bien les unités sous les unités. »). Jamais de reproche.
- Ajoute la branche À QUOI ÇA SERT ? seulement si le cours le permet : une phrase qui dit pour quoi faire dans la vie courante.
- Tutoie l'élève, phrases courtes, vocabulaire de son âge, aucun mot technique sans définition. Ton positif, un peu d'humour doux possible dans anchor.
- Contrôle avant de répondre : une seule notion ; DÉFINITION présente ; 3 à 5 branches aux noms de la liste ; étapes à l'impératif ; un exemple résolu complet avec phrase-réponse ; 2 alertes au plus ; aucun détail inutile.

## Matière : mathematiques
- Rubriques habituelles : DÉFINITION, RÈGLE ou FORMULES, CALCUL ou CONVERTIR, TABLEAU, ZOOM SUR.
- Pour les unités, la branche TABLEAU contient un bloc table de conversion : une colonne par unité, l'unité principale signalée dans l'en-tête (ex. « g (unité) »).
- Montre une décomposition sous 2 ou 3 formes équivalentes quand elle aide (3 826 = 3 000 + 800 + 20 + 6).
- Pour un ordre de grandeur, montre l'arrondi puis le calcul simplifié (482 × 54 ≈ 500 × 50).
- En géométrie, nomme les points avec des lettres majuscules et indique dans le texte ce qui est codé (côtés égaux, angle droit).

## Matière : francais
- Rubriques habituelles : DÉFINITION, TYPES ou FORMATION, TERMINAISONS ou RÈGLE, EN PRATIQUE, ZOOM SUR.
- La branche EN PRATIQUE contient une phrase simple analysée dans un bloc annotated (nature ou fonction de chaque mot).
- En conjugaison, une branche TERMINAISONS par groupe de verbes, toutes construites pareil : pronom, radical/terminaison, exemple. Les cas particuliers (être, avoir) vont dans ZOOM SUR.
- Pour une formation de mots, donne le modèle de transformation puis les exemples (-ant → -amment : courant → couramment).
