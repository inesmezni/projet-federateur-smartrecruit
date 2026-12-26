import { useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { connecter, inscrire } from '../api/services'
import { accueil, useAuth } from '../auth/AuthContext'
import Champ from '../components/Champ'
import { Logo, Message } from '../components/Commun'

// Connexion et inscription : même écran, un onglet pour chacune
export default function Authentification({ inscription = false }) {
  const { utilisateur, sessionExpiree, ouvrirSession } = useAuth()
  const { state } = useLocation()
  const [saisie, setSaisie] = useState({ prenom: '', nom: '', email: '', motDePasse: '' })
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)

  // Déjà connecté, ou connexion réussie : page demandée au départ, sinon accueil du rôle
  if (utilisateur) return <Navigate to={state?.retour || accueil(utilisateur)} replace />

  const champ = (nom) => ({
    id: nom,
    valeur: saisie[nom],
    surSaisie: (valeur) => setSaisie({ ...saisie, [nom]: valeur }),
    erreur: erreur?.details?.[nom],
    required: true,
  })

  async function envoyer(e) {
    e.preventDefault()
    setErreur(null)
    setEnvoi(true)
    try {
      // Dans les deux cas le backend renvoie un token : l'inscription connecte directement
      ouvrirSession(await (inscription ? inscrire(saisie) : connecter(saisie.email, saisie.motDePasse)))
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <div className="auth">
      <section className="auth-texte">
        <Logo />
        <h1>Un espace pour chaque rôle.</h1>
        <p>Après connexion, vous accédez à l'espace correspondant à votre rôle.</p>
        <div><strong>Candidat</strong>Consulter les offres, déposer son CV, suivre ses candidatures.</div>
        <div><strong>Recruteur</strong>Publier des offres, voir les candidats classés par l'IA, construire la shortlist.</div>
      </section>
      <main>
        <form className="carte" onSubmit={envoyer}>
          <nav className="onglets">
            <Link to="/connexion" state={state} aria-current={inscription ? undefined : 'page'}>Connexion</Link>
            <Link to="/inscription" state={state} aria-current={inscription ? 'page' : undefined}>Inscription</Link>
          </nav>
          <h2>{inscription ? 'Créer un compte candidat' : 'Bon retour'}</h2>
          {sessionExpiree && !inscription && <Message type="attention">Votre session a expiré. Reconnectez-vous.</Message>}
          {inscription && (
            <div className="champs">
              <Champ libelle="Prénom" autoComplete="given-name" maxLength={100} {...champ('prenom')} />
              <Champ libelle="Nom" autoComplete="family-name" maxLength={100} {...champ('nom')} />
            </div>
          )}
          <Champ libelle="E-mail" type="email" autoComplete="email" placeholder="vous@exemple.com" {...champ('email')} />
          {inscription
            ? <Champ libelle="Mot de passe" type="password" autoComplete="new-password" minLength={8} maxLength={72}
                aide="8 caractères minimum" {...champ('motDePasse')} />
            : <Champ libelle="Mot de passe" type="password" autoComplete="current-password" {...champ('motDePasse')} />}
          {erreur && <Message type="erreur">{erreur.message}</Message>}
          <button className="bouton large" disabled={envoi}>
            {envoi ? 'Un instant…' : inscription ? 'Créer mon compte' : 'Se connecter'}
          </button>
        </form>
      </main>
    </div>
  )
}
