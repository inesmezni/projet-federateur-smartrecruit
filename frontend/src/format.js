// Libellés français des codes du backend et mise en forme

export const RECOMMANDATIONS = {
  PRIORITAIRE: { libelle: 'Prioritaire', ton: 'vert' },
  A_ETUDIER: { libelle: 'À étudier', ton: 'orange' },
  NON_ADAPTE: { libelle: 'Non adapté', ton: 'rouge' },
}

export const STATUTS = {
  EN_ATTENTE: { libelle: 'En attente', ton: 'gris' },
  SHORTLIST: { libelle: 'Shortlist', ton: 'vert' },
  REFUSE: { libelle: 'Refusé', ton: 'rouge' },
}

const ERREURS_IA = {
  CV_NON_LISIBLE_422: 'CV non lisible (422)',
  CV_NON_LISIBLE: 'CV non lisible (422)',
  AI_TIMEOUT: "L'IA n'a pas répondu à temps",
  AI_INDISPONIBLE: 'Service IA injoignable',
}
export const erreurIa = (code) => ERREURS_IA[code] || `Analyse en échec (${code || 'erreur inconnue'})`

export const score = (valeur) => Number(valeur).toLocaleString('fr-FR', { maximumFractionDigits: 1 })
export const ratio = (valeur) => Number(valeur).toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
export const annees = (ans) => `${ans} an${ans > 1 ? 's' : ''}`
export const experience = (ans) => (ans > 0 ? `${annees(ans)} min.` : 'Débutant accepté')
export const initiales = (nomComplet) =>
  nomComplet.split(/\s+/).filter(Boolean).map((mot) => mot[0]).slice(0, 2).join('').toUpperCase()

export const date = (valeur) => new Date(valeur).toLocaleDateString('fr-FR')
export const dateHeure = (valeur) => new Date(valeur).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })

// « aujourd'hui », « il y a 2 jours », « il y a 1 semaine »…
export function ilYA(valeur) {
  const jours = Math.floor((Date.now() - new Date(valeur)) / 86_400_000)
  if (jours < 1) return "aujourd'hui"
  if (jours < 7) return `il y a ${jours} jour${jours > 1 ? 's' : ''}`
  if (jours < 31) return `il y a ${Math.floor(jours / 7)} semaine${jours >= 14 ? 's' : ''}`
  return `le ${date(valeur)}`
}
