import { Link, useParams } from 'react-router-dom'
import { mesCandidatures, trouverOffre } from '../api/services'
import { useAuth } from '../auth/AuthContext'
import { Badge, Chargement, Competences, Info, Message, Statut } from '../components/Commun'
import DepotCv from '../components/DepotCv'
import { annees, date, ilYA } from '../format'
import { useChargement } from '../useChargement'

export default function OffreDetail() {
  const { id } = useParams()
  const { utilisateur } = useAuth()
  const estCandidat = utilisateur?.role === 'CANDIDAT'

  // L'offre et, pour un candidat, sa candidature éventuelle à cette offre
  const { donnees, erreur, chargement } = useChargement(async () => {
    const [offre, candidatures] = await Promise.all([trouverOffre(id), estCandidat ? mesCandidatures() : []])
    return { offre, candidature: candidatures.find((c) => c.offreId === id) }
  }, [id, estCandidat])

  if (chargement) return <Chargement />
  if (erreur) {
    return <Message type="erreur">{[404, 422].includes(erreur.status) ? "Cette offre n'existe pas ou plus." : erreur.message}</Message>
  }

  const { offre, candidature } = donnees
  return (
    <>
      <Link to="/offres" className="retour">← Retour aux offres</Link>
      <div className="colonnes-offre">
        <section className="carte">
          <Badge>Publiée {ilYA(offre.createdAt)}</Badge>
          <h1>{offre.titre}</h1>
          <p className="discret">Proposée par {offre.recruteur}</p>
          <h3>Description du poste</h3>
          <p className="description">{offre.description || 'Aucune description.'}</p>
          <div className="champs">
            <div><h3>Compétences requises</h3><Competences noms={offre.competencesRequises} ton="fonce" /></div>
            <div><h3>Compétences souhaitées</h3><Competences noms={offre.competencesSouhaitees} /></div>
          </div>
          <div className="infos">
            <Info libelle="Expérience minimale">{offre.experienceMin > 0 ? annees(offre.experienceMin) : 'Débutant accepté'}</Info>
          </div>
        </section>
        <aside>
          {candidature ? (
            <div className="carte">
              <h2>Vous avez déjà postulé</h2>
              <p>{candidature.cvFileName}<br /><span className="discret">Envoyé le {date(candidature.createdAt)}</span></p>
              <Statut code={candidature.statut} />
              <p><Link className="fort" to="/mes-candidatures">Voir mes candidatures →</Link></p>
            </div>
          ) : offre.statut !== 'ACTIVE' ? (
            <Message type="attention">Cette offre est clôturée : elle n'accepte plus de candidatures.</Message>
          ) : estCandidat ? (
            <DepotCv offreId={offre.id} />
          ) : !utilisateur && (
            <div className="carte">
              <h2>Postuler à cette offre</h2>
              <p>Connectez-vous avec un compte candidat pour déposer votre CV.</p>
              <Link className="bouton large" to="/connexion" state={{ retour: `/offres/${offre.id}` }}>Se connecter</Link>
            </div>
          )}
        </aside>
      </div>
    </>
  )
}
