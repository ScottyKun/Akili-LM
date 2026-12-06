import { useMemo } from 'react';
import katex from 'katex';
import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';
import { repairLatex } from '@/lib/latex';

/**
 * Formule LaTeX rendue avec KaTeX (hébergé avec l'application, aucun appel extérieur).
 * Avec le code couleur des chiffres, les fractions prennent les couleurs des fiches de référence :
 * numérateur orange, dénominateur vert (classes CSS, donc lisibles aussi en thème sombre).
 */
const colorFractions = (tex: string) =>
  tex.replace(/\\[dt]?frac\s*\{([^{}]*)\}\s*\{([^{}]*)\}/g, '\\dfrac{\\htmlClass{frac-num}{$1}}{\\htmlClass{frac-den}{$2}}');

const MathText = ({ tex, display = false }: { tex: string; display?: boolean }) => {
  const { numberColorCode } = useReadingSettings();
  const html = useMemo(() => {
    const source = repairLatex(tex);
    try {
      return katex.renderToString(numberColorCode ? colorFractions(source) : source, {
        displayMode: display,
        throwOnError: false,
        strict: 'ignore',
        // Seule commande « de confiance » autorisée : la classe de couleur posée ci-dessus.
        trust: (context) => context.command === '\\htmlClass',
      });
    } catch {
      return null;
    }
  }, [tex, display, numberColorCode]);

  if (html === null) return <span>{tex}</span>;
  return <span className="akili-math" dangerouslySetInnerHTML={{ __html: html }} />;
};

export default MathText;
