import { createContext, useContext, useEffect, useState } from 'react'
import { definirSessionExpiree, effacerSession, enregistrerSession, lireSession } from '../api/client'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

// Page d'accueil de chaque rôle
export const accueil = (utilisateur) => (utilisateur?.role === 'RECRUTEUR' ? '/recruteur/offres' : '/offres')

// Partage l'utilisateur connecté avec toute l'application
export function AuthProvider({ children }) {
  const [utilisateur, setUtilisateur] = useState(() => lireSession()?.utilisateur ?? null)
  const [sessionExpiree, setSessionExpiree] = useState(false)

  // reponse : { token, expireLe, utilisateur } renvoyé par /auth/login ou /auth/register
  function ouvrirSession(reponse) {
    enregistrerSession(reponse)
    setSessionExpiree(false)
    setUtilisateur(reponse.utilisateur)
  }

  function deconnecter() {
    effacerSession()
    setSessionExpiree(false)
    setUtilisateur(null)
  }

  // Token refusé par le backend (401) : retour à la connexion
  useEffect(() => {
    definirSessionExpiree(() => {
      effacerSession()
      setSessionExpiree(true)
      setUtilisateur(null)
    })
  }, [])

  return (
    <AuthContext.Provider value={{ utilisateur, sessionExpiree, ouvrirSession, deconnecter }}>
      {children}
    </AuthContext.Provider>
  )
}
