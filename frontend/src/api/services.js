// Une fonction par route du backend (voir backend/README.md)
import { requete } from './client'

// Authentification
export const connecter = (email, motDePasse) =>
  requete('/auth/login', { methode: 'POST', json: { email, motDePasse }, publique: true })
export const inscrire = (compte) =>
  requete('/auth/register', { methode: 'POST', json: compte, publique: true })

// Offres
export const listerOffres = () => requete('/offres', { publique: true })
export const trouverOffre = (id) => requete(`/offres/${id}`, { publique: true })
export const mesOffres = () => requete('/offres/mes')
export const creerOffre = (offre) => requete('/offres', { methode: 'POST', json: offre })
export const modifierOffre = (id, offre) => requete(`/offres/${id}`, { methode: 'PUT', json: offre })
export const supprimerOffre = (id) => requete(`/offres/${id}`, { methode: 'DELETE' })

// filtres facultatifs : { scoreMin, competence }, appliqués par le backend
export function classement(offreId, filtres = {}) {
  const actifs = Object.entries(filtres).filter(([, valeur]) => valeur !== '')
  const parametres = new URLSearchParams(actifs).toString()
  return requete(`/offres/${offreId}/classement${parametres && `?${parametres}`}`)
}

// Offre du recruteur à montrer en premier : une qui a des candidatures, à défaut la plus récente
export async function premierClassement() {
  const offres = await mesOffres()
  const listes = await Promise.all(offres.map((o) => classement(o.id)))
  const i = Math.max(0, listes.findIndex((candidats) => candidats.length > 0))
  return { offre: offres[i], candidats: listes[i] || [] }
}

// Candidatures
export const mesCandidatures = () => requete('/candidatures/mes')
export const changerStatut = (candidatureId, statut) =>
  requete(`/candidatures/${candidatureId}/statut`, { methode: 'PATCH', json: { statut } })

// POST /analyze plutôt que POST /candidatures : même dépôt, mais la réponse contient le score
export function postuler(offreId, fichier) {
  const formData = new FormData()
  formData.append('offreId', offreId)
  formData.append('cv', fichier)
  return requete('/analyze', { methode: 'POST', formData })
}

export const telechargerCv = (candidatureId) => requete(`/candidatures/${candidatureId}/cv`, { blob: true })

// Analyses d'une candidature, de la plus récente à la plus ancienne
export const analyses = (candidatureId) => requete(`/candidatures/${candidatureId}/analyses`)
export const relancerAnalyse = (candidatureId) => requete(`/candidatures/${candidatureId}/analyses`, { methode: 'POST' })
