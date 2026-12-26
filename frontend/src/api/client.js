// Point de passage unique de tous les appels au backend

// VITE_API_URL peut valoir ".../api" ou ".../api/v1" : on obtient toujours ".../api/v1"
function adresseApi(valeur) {
  const url = (valeur || 'http://localhost:8080/api/v1').trim().replace(/\/+$/, '')
  return /\/v\d+$/.test(url) ? url : `${url}/v1`
}

const API_URL = adresseApi(import.meta.env.VITE_API_URL)
const CLE_SESSION = 'smartrecruit.session'

// --- Session : { token, expireLe, utilisateur }, gardée jusqu'à la fermeture de l'onglet ---

export function lireSession() {
  try {
    const session = JSON.parse(sessionStorage.getItem(CLE_SESSION))
    if (session?.token && new Date(session.expireLe) > new Date()) return session
  } catch {
    // Contenu illisible : traité comme une absence de session
  }
  sessionStorage.removeItem(CLE_SESSION)
  return null
}

export function enregistrerSession(session) {
  sessionStorage.setItem(CLE_SESSION, JSON.stringify(session))
}

export function effacerSession() {
  sessionStorage.removeItem(CLE_SESSION)
}

// --- Erreurs ---

export class ApiError extends Error {
  constructor(status, code, message, details) {
    super(message)
    this.status = status
    this.code = code
    this.details = details || {} // erreurs de validation, par champ
  }
}

// Appelée quand le backend refuse le token (fournie par AuthContext)
let surSessionExpiree = () => {}
export function definirSessionExpiree(fonction) {
  surSessionExpiree = fonction
}

// --- Requête HTTP ---
// json : corps JSON ; formData : envoi de fichier ; publique : sans token ; blob : réponse binaire (PDF)
export async function requete(chemin, { methode = 'GET', json, formData, publique = false, blob = false } = {}) {
  const headers = { 'Accept-Language': 'fr' }
  if (json) headers['Content-Type'] = 'application/json'

  const token = publique ? null : lireSession()?.token
  if (token) headers.Authorization = `Bearer ${token}`

  let reponse
  try {
    reponse = await fetch(API_URL + chemin, {
      method: methode,
      headers,
      body: json ? JSON.stringify(json) : formData,
    })
  } catch {
    throw new ApiError(0, 'RESEAU', 'Le serveur est injoignable. Vérifiez que le backend est démarré.')
  }

  if (!reponse.ok) {
    const erreur = await reponse.json().catch(() => null)
    if (reponse.status === 401 && token && token === lireSession()?.token) surSessionExpiree()
    throw new ApiError(reponse.status, erreur?.errorCode, erreur?.message || `Erreur ${reponse.status}`, erreur?.details)
  }
  if (reponse.status === 204) return null
  return blob ? reponse.blob() : reponse.json()
}
