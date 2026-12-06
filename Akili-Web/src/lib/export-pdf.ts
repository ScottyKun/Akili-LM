/**
 * Export d'un élément de la page en PDF A4 paysage (fiche de révision).
 *
 * L'élément est photographié (html-to-image, MIT) puis posé dans un PDF (jsPDF, MIT). Le rendu est identique dans
 * tous les navigateurs et ne dépend pas de leur moteur d'impression (sauts de page, grilles coupées).
 * Les deux bibliothèques sont chargées seulement au moment de l'export.
 * Si l'image est trop haute pour rester lisible sur une page, elle est répartie sur plusieurs pages.
 */
const PAGE = { width: 297, height: 210, margin: 7 }; // mm
/** En dessous de cette échelle (mm par pixel CSS), le texte de 17 px ferait moins de 8 points : on passe à plusieurs pages. */
const MIN_SCALE = 0.17;

const loadImage = (src: string) =>
  new Promise<HTMLImageElement>((resolve, reject) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = reject;
    img.src = src;
  });

export const exportElementToPdf = async (element: HTMLElement, fileName: string) => {
  const [{ toCanvas }, { jsPDF }] = await Promise.all([import('html-to-image'), import('jspdf')]);
  await document.fonts.ready;
  const background = getComputedStyle(document.body).backgroundColor || '#ffffff';
  const canvas = await toCanvas(element, { pixelRatio: 2, backgroundColor: background, cacheBust: true });

  const pdf = new jsPDF({ orientation: 'landscape', unit: 'mm', format: 'a4' });
  const usableW = PAGE.width - 2 * PAGE.margin;
  const usableH = PAGE.height - 2 * PAGE.margin;
  const cssWidth = element.offsetWidth;
  const cssHeight = element.offsetHeight;
  const fitScale = Math.min(usableW / cssWidth, usableH / cssHeight);

  if (fitScale >= MIN_SCALE) {
    const w = cssWidth * fitScale;
    const h = cssHeight * fitScale;
    pdf.addImage(canvas, 'PNG', (PAGE.width - w) / 2, (PAGE.height - h) / 2, w, h);
  } else {
    // Pleine largeur, découpée en tranches de la hauteur d'une page.
    const scale = usableW / cssWidth;
    const sliceCss = usableH / scale;
    const ratio = canvas.width / cssWidth;
    for (let top = 0, page = 0; top < cssHeight; top += sliceCss, page++) {
      const heightCss = Math.min(sliceCss, cssHeight - top);
      const slice = document.createElement('canvas');
      slice.width = canvas.width;
      slice.height = Math.ceil(heightCss * ratio);
      const ctx = slice.getContext('2d');
      if (!ctx) break;
      ctx.fillStyle = background;
      ctx.fillRect(0, 0, slice.width, slice.height);
      ctx.drawImage(canvas, 0, Math.floor(top * ratio), canvas.width, slice.height, 0, 0, slice.width, slice.height);
      if (page > 0) pdf.addPage();
      pdf.addImage(await loadImage(slice.toDataURL('image/png')), 'PNG', PAGE.margin, PAGE.margin, usableW, heightCss * scale);
    }
  }
  pdf.save(fileName);
};

/** Nom de fichier lisible et sans caractères spéciaux : « Fiche - Les fractions.pdf ». */
export const pdfFileName = (title: string) =>
  `Fiche - ${title.normalize('NFC').replace(/[^\p{L}\p{N} _.-]/gu, ' ').replace(/\s+/g, ' ').trim() || 'revision'}.pdf`;
