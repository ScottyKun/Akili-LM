import type { MindCard } from './types';

/**
 * Carte mentale fictive pour l'aperçu de l'administration : la forme exacte que produit le workflow
 * « AkiliLM - Fiches de revision ».
 */
export const sampleCard: MindCard = {
  title: 'Les fractions',
  anchor: { icon: 'pizza', object: 'une pizza partagée', phrase: 'Une fraction, c’est ta part de pizza !' },
  branches: [
    {
      rubric: 'DÉFINITION',
      blocks: [{ type: 'paragraph', text: 'Une fraction, c’est partager, découper, prendre une part d’un tout.' }],
    },
    {
      rubric: 'VOCABULAIRE',
      blocks: [
        { type: 'definition', term: 'numérateur', text: 'le nombre du haut, les parts que je prends.' },
        { type: 'definition', term: 'dénominateur', text: 'le nombre du bas, les parts égales du tout.' },
      ],
    },
    {
      rubric: 'RÈGLE',
      blocks: [
        {
          type: 'steps',
          title: 'Lire une fraction',
          items: [
            'Ouvre l’œil : lis le nombre du bas.',
            'Coupe le gâteau : partage en parts égales.',
            'Sers-toi : colorie le nombre du haut.',
            'Vérifie : compte tes parts.',
          ],
        },
      ],
    },
    {
      rubric: 'ZOOM SUR',
      blocks: [{ type: 'tip', text: '$4/4 = 1$ : tu as pris toute la pizza.' }],
    },
    {
      rubric: 'À QUOI ÇA SERT ?',
      blocks: [{ type: 'paragraph', text: 'Lire une recette : $\\frac{3}{4}$ de litre de lait, ou partager 1 250 g de farine.' }],
    },
  ],
  worked_example: {
    statement: 'Léa mange 3 parts d’une pizza coupée en 8. Quelle fraction a-t-elle mangée ?',
    steps: ['La pizza est coupée en 8 parts égales : le dénominateur est 8.', 'Léa prend 3 parts : le numérateur est 3.'],
    answer: 'Léa a mangé $\\frac{3}{8}$ de la pizza.',
  },
  alerts: ['Coupe toujours en parts égales.', 'Le dénominateur ne peut pas être 0.'],
  to_remember: ['Le nombre du bas dit en combien on coupe.', 'Le nombre du haut dit combien on prend.'],
  key_terms: ['numérateur', 'dénominateur', 'parts égales'],
};
