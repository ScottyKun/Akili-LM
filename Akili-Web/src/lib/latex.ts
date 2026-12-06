/**
 * Réparation des formules LaTeX abîmées par le JSON.
 *
 * Le modèle écrit souvent « $\frac{2}{5}$ » avec un seul antislash dans son JSON. Au JSON.parse, « \f » devient un
 * caractère de saut de page et il ne reste que « rac{2}{5} » (KaTeX l'affiche alors en rouge). Même chose pour
 * « \t » (\times, \text), « \b » (\beta, \begin), « \r » (\right) et « \n » (\neq, \nabla).
 * On remet l'antislash devant ces caractères de contrôle : ils n'ont rien à faire dans un texte de cours.
 */
export const repairLatex = (value: string): string =>
  value
    .replace(/\f/g, '\\f')
    .split('\u0008').join('\\b')
    .replace(/\t(?=[a-zA-Z])/g, '\\t')
    .replace(/\r(?=[a-zA-Z])/g, '\\r')
    .replace(/\n(?=(?:eq|e|abla|u|ot|ewline)(?![a-zA-Z]))/g, '\\n');
