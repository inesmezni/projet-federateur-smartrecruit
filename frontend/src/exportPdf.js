import { RECOMMANDATIONS, score } from './format'

// Crée et télécharge le PDF de la shortlist, directement dans le navigateur
export async function exporterShortlist(offre, candidats) {
  // Bibliothèques chargées au premier export seulement, pour garder une application légère
  const [{ jsPDF }, { autoTable }] = await Promise.all([import('jspdf'), import('jspdf-autotable')])
  const pdf = new jsPDF()

  pdf.setFontSize(18)
  const titre = pdf.splitTextToSize(`Shortlist : ${offre.titre}`, 180)
  pdf.text(titre, 14, 20)
  const y = 20 + titre.length * 8
  pdf.setFontSize(10)
  pdf.text(`Exportée le ${new Date().toLocaleDateString('fr-FR')} par SmartRecruit`, 14, y)

  autoTable(pdf, {
    startY: y + 6,
    head: [['Candidat', 'Score', 'Recommandation', 'Compétences trouvées', 'Compétences manquantes']],
    body: candidats.map((c) => [
      c.candidat,
      c.scoreGlobal == null ? 'Non analysé' : `${score(c.scoreGlobal)} / 100`,
      RECOMMANDATIONS[c.recommandation]?.libelle || '-',
      c.competencesTrouvees.join(', ') || '-',
      c.competencesManquantes.join(', ') || '-',
    ]),
    headStyles: { fillColor: [50, 70, 211] },
    styles: { fontSize: 9 },
    columnStyles: { 0: { cellWidth: 34 }, 1: { cellWidth: 22 }, 2: { cellWidth: 32 } },
  })

  // Titre sans accents ni caractères interdits dans un nom de fichier
  const nom = offre.titre.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-zA-Z0-9]+/g, '-').replace(/^-|-$/g, '')
  pdf.save(`shortlist-${nom.toLowerCase() || 'offre'}.pdf`)
}
