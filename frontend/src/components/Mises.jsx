// Mises en page : site public (bandeau en haut) et espace recruteur (menu à gauche)
import { Link, NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { Avatar, Logo } from './Commun'

const nomComplet = (u) => `${u.prenom} ${u.nom}`

export function SitePublic() {
  const { utilisateur, deconnecter } = useAuth()
  return (
    <div className="site">
      <header className="bandeau">
        <Logo />
        <nav>
          <NavLink to="/offres">Offres d'emploi</NavLink>
          {!utilisateur && <Link to="/#comment-ca-marche">Comment ça marche</Link>}
          {utilisateur?.role === 'CANDIDAT' && <NavLink to="/mes-candidatures">Mes candidatures</NavLink>}
          {utilisateur?.role === 'RECRUTEUR' && <NavLink to="/recruteur/offres">Espace recruteur</NavLink>}
          {utilisateur ? (
            <>
              <span className="compte"><Avatar nom={nomComplet(utilisateur)} />{nomComplet(utilisateur)}</span>
              <button className="lien" onClick={deconnecter}>Se déconnecter</button>
            </>
          ) : (
            <>
              <Link className="bouton secondaire" to="/connexion">Se connecter</Link>
              <Link className="bouton" to="/inscription">S'inscrire</Link>
            </>
          )}
        </nav>
      </header>
      <main><Outlet /></main>
      <footer><span>SmartRecruit — Projet Fédérateur 2026</span><span>L'IA classe, le recruteur décide.</span></footer>
    </div>
  )
}

export function EspaceRecruteur() {
  const { utilisateur, deconnecter } = useAuth()
  return (
    <div className="espace">
      <aside className="menu">
        <Logo />
        <nav>
          <NavLink to="/recruteur/offres" end>Mes offres</NavLink>
          <NavLink to="/recruteur/candidats">Candidats classés</NavLink>
          <Link to="/">Voir le site public</Link>
        </nav>
        <div className="compte">
          <Avatar nom={nomComplet(utilisateur)} />
          <div>
            <strong>{nomComplet(utilisateur)}</strong>
            <button className="lien" onClick={deconnecter}>Se déconnecter</button>
          </div>
        </div>
      </aside>
      <main><Outlet /></main>
    </div>
  )
}
