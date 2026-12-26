import { useState } from 'react'
import { Link } from 'react-router-dom'
import { classement, mesOffres, modifierOffre, supprimerOffre } from '../api/services'
import { Badge, Chargement, Message } from '../components/Commun'
import OffreFormulaire from '../components/OffreFormulaire'
import { experience } from '../format'
import { useChargement } from '../useChargement'

const enAttente = (candidat) => !['success', 'failed'].includes(candidat.statutAnalyse)

export default function MesOffres() {
  // Le backend ne fournit pas de compteurs : on les calcule avec le classement de chaque offre
  const { donnees: offres, erreur, chargement, recharger } = useChargement(async () => {
    const liste = await mesOffres()
    return Promise.all(liste.map(async (o) => ({ ...o, candidats: await classement(o.id) })))
  })
  const [edition, setEdition] = useState(null) // null, 'nouvelle' ou l'offre à modifier
  const [erreurAction, setErreurAction] = useState(null)
  const [enCours, setEnCours] = useState(false)

  async function executer(action) {
    setErreurAction(null)
    setEnCours(true)
    try {
      await action()
      await recharger()
    } catch (err) {
      setErreurAction(err.message)
    } finally {
      setEnCours(false)
    }
  }

  // PUT remplace toute l'offre : on renvoie ses valeurs actuelles avec le nouveau statut
  const changerStatut = ({ id, titre, description, experienceMin, competencesRequises, competencesSouhaitees }, statut) =>
    executer(() => modifierOffre(id, { titre, description, experienceMin, competencesRequises, competencesSouhaitees, statut }))

  function supprimer(offre) {
    const question = `Supprimer « ${offre.titre} » ?\nSes candidatures, leurs analyses et leurs CV seront définitivement supprimés.`
    if (!window.confirm(question)) return
    setEdition(null)
    executer(() => supprimerOffre(offre.id))
  }

  const candidats = offres?.flatMap((o) => o.candidats) || []
  return (
    <>
      <div className="ligne">
        <div><h1>Mes offres</h1><p className="discret">Créez, modifiez et suivez vos offres d'emploi.</p></div>
        <button className="bouton" onClick={() => setEdition('nouvelle')}>+ Nouvelle offre</button>
      </div>
      {chargement && !offres && <Chargement />}
      {(erreur || erreurAction) && <Message type="erreur">{erreur?.message || erreurAction}</Message>}

      {offres && (
        <div className="chiffres">
          <div className="carte">Offres actives<strong>{offres.filter((o) => o.statut === 'ACTIVE').length}</strong></div>
          <div className="carte">Candidatures reçues<strong>{candidats.length}</strong></div>
          <div className="carte">Analyses IA en attente<strong className="orange">{candidats.filter(enAttente).length}</strong></div>
        </div>
      )}
      {offres?.length === 0 && <Message>Vous n'avez pas encore d'offre.</Message>}
      {offres?.length > 0 && (
        <div className="tableau">
          <table>
            <thead><tr><th>Offre</th><th>Compétences requises</th><th>Candidatures</th><th>Actions</th></tr></thead>
            <tbody>
              {offres.map((o) => {
                const active = o.statut === 'ACTIVE'
                return (
                  <tr key={o.id}>
                    <td><strong>{o.titre}</strong><small>{experience(o.experienceMin)}</small>{!active && <Badge>Clôturée</Badge>}</td>
                    <td>{o.competencesRequises.join(', ')}</td>
                    <td><strong>{o.candidats.length}</strong></td>
                    <td>
                      <div className="actions">
                        <Link className="bouton petit doux" to={`/recruteur/candidats/${o.id}`}>Candidats</Link>
                        <button className="bouton petit secondaire" onClick={() => setEdition(o)}>Modifier</button>
                        <button className="bouton petit secondaire" disabled={enCours}
                          onClick={() => changerStatut(o, active ? 'CLOTUREE' : 'ACTIVE')}>{active ? 'Clôturer' : 'Rouvrir'}</button>
                        <button className="bouton petit danger" disabled={enCours} onClick={() => supprimer(o)}>Supprimer</button>
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
      {edition && (
        <OffreFormulaire key={edition.id || edition} offre={edition === 'nouvelle' ? null : edition}
          surAnnulation={() => setEdition(null)} surFin={() => { setEdition(null); recharger() }} />
      )}
    </>
  )
}
