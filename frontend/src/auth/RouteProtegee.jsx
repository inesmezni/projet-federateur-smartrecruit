import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { accueil, useAuth } from './AuthContext'

// Réserve des pages à un rôle. C'est un confort d'affichage : la vraie sécurité est dans le backend (401, 403).
export default function RouteProtegee({ role }) {
  const { utilisateur } = useAuth()
  const { pathname } = useLocation()

  if (!utilisateur) return <Navigate to="/connexion" replace state={{ retour: pathname }} />
  if (utilisateur.role !== role) return <Navigate to={accueil(utilisateur)} replace />
  return <Outlet />
}
