import { Link } from 'react-router-dom'
import { mesCandidatures } from '../api/services'
import { Chargement, Message, Statut } from '../components/Commun'
import { date } from '../format'
import { useChargement } from '../useChargement'

export default function MesCandidatures() {
  const { donnees: candidatures, erreur, chargement } = useChargement(mesCandidatures)

  return (
    <div className="page-etroite">
      <h1>Mes candidatures</h1>
      <p className="discret">Suivez l'état de vos dossiers.</p>
      {chargement && <Chargement />}
      {erreur && <Message type="erreur">{erreur.message}</Message>}
      {candidatures?.length === 0 && (
        <Message>Vous n'avez encore postulé à aucune offre. <Link to="/offres">Voir les offres</Link></Message>
      )}
      {candidatures?.length > 0 && (
        <div className="tableau">
          <table>
            <thead><tr><th>Offre</th><th>Envoyée le</th><th>Statut</th></tr></thead>
            <tbody>
              {candidatures.map((c) => (
                <tr key={c.id}>
                  <td><Link className="nom" to={`/offres/${c.offreId}`}>{c.offreTitre}</Link><small>{c.cvFileName}</small></td>
                  <td>{date(c.createdAt)}</td>
                  <td><Statut code={c.statut} />{c.statutUpdatedAt && <small>le {date(c.statutUpdatedAt)}</small>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
