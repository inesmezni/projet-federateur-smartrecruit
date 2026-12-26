import { useState } from 'react'
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom'
import { analyses, classement, mesOffres, premierClassement } from '../api/services'
import { Chargement, Competences, Message, Recommandation, Score, Statut } from '../components/Commun'
import { exporterShortlist } from '../exportPdf'
import { RECOMMANDATIONS, annees, erreurIa } from '../format'
import { useChargement } from '../useChargement'

const SANS_FILTRE = { scoreMin: '', competence: '', recommandation: '' }

// Le classement ne contient pas l'expérience et le diplôme : on les lit dans la dernière analyse
async function avecProfil(candidat) {
  if (candidat.statutAnalyse !== 'success') return candidat
  const [derniere] = await analyses(candidat.candidatureId).catch(() => [])
  return { ...candidat, profil: derniere?.resultat?.profil_extrait }
}

// Menu « Candidats classés » : ouvre l'offre qui a reçu des candidatures, à défaut la plus récente
export function PremierClassement() {
  const { donnees, erreur } = useChargement(premierClassement)
  if (erreur) return <Message type="erreur">{erreur.message}</Message>
  if (!donnees) return <Chargement />
  if (!donnees.offre) return <Message>Vous n'avez pas encore d'offre. <Link to="/recruteur/offres">Créer une offre</Link></Message>
  return <Navigate to={`/recruteur/candidats/${donnees.offre.id}`} replace />
}

// Candidats d'une offre, déjà triés par score décroissant par le backend
export default function Classement() {
  const { id } = useParams()
  const naviguer = useNavigate()
  const [filtres, setFiltres] = useState(SANS_FILTRE)
  const [erreurExport, setErreurExport] = useState(null)
  const { scoreMin, competence, recommandation } = filtres
  const filtresActifs = Boolean(scoreMin || competence || recommandation)

  // « tous » sert au rang et à la shortlist, qui ne doivent pas dépendre des filtres
  const { donnees, erreur, chargement, recharger } = useChargement(async () => {
    const [offres, tous] = await Promise.all([mesOffres(), classement(id)])
    const filtres = scoreMin || competence ? await classement(id, { scoreMin, competence }) : tous
    // Le backend filtre par score et compétence ; la recommandation est filtrée ici
    const candidats = filtres.filter((c) => !recommandation || c.recommandation === recommandation)
    return { offres, offre: offres.find((o) => o.id === id), tous, candidats: await Promise.all(candidats.map(avecProfil)) }
  }, [id, scoreMin, competence, recommandation])

  if (!donnees) return erreur ? <Message type="erreur">{erreur.message}</Message> : <Chargement />

  const { offres, offre, tous, candidats } = donnees
  const shortlist = tous.filter((c) => c.statutCandidature === 'SHORTLIST')
  const rang = (candidat) => tous.findIndex((c) => c.candidatureId === candidat.candidatureId) + 1

  async function exporter() {
    setErreurExport(null)
    try {
      await exporterShortlist(offre, shortlist)
    } catch {
      setErreurExport("Le PDF n'a pas pu être créé.")
    }
  }

  return (
    <>
      <Link to="/recruteur/offres" className="retour">← Mes offres</Link>
      <div className="ligne">
        <div>
          <h1>{offre.titre}</h1>
          <p className="discret">
            {tous.length} candidature{tous.length > 1 ? 's' : ''} · classées par score d'adéquation IA (0-100)
            {filtresActifs && ` · ${candidats.length} affichée${candidats.length > 1 ? 's' : ''}`}
          </p>
        </div>
        <div className="actions">
          <button className="bouton secondaire" onClick={recharger} disabled={chargement}>
            {chargement ? 'Actualisation…' : 'Actualiser'}
          </button>
          <button className="bouton secondaire" onClick={exporter} disabled={shortlist.length === 0}>Exporter la shortlist (PDF)</button>
          {shortlist.length === 0 && <span className="discret">Aucun candidat en shortlist</span>}
        </div>
      </div>
      {erreurExport && <Message type="erreur">{erreurExport}</Message>}

      <Filtres key={id} competences={[...offre.competencesRequises, ...offre.competencesSouhaitees]}
        surFiltre={setFiltres} actifs={filtresActifs}>
        {offres.length > 1 && (
          <div>
            <label htmlFor="offre">Offre</label>
            <select id="offre" value={id} onChange={(e) => { setFiltres(SANS_FILTRE); naviguer(`/recruteur/candidats/${e.target.value}`) }}>
              {offres.map((o) => <option key={o.id} value={o.id}>{o.titre}</option>)}
            </select>
          </div>
        )}
      </Filtres>

      {tous.length === 0 ? <Message>Aucune candidature pour cette offre.</Message>
        : candidats.length === 0 ? <Message>Aucun candidat ne correspond aux filtres.</Message> : (
          <div className="tableau">
            <table>
              <thead>
                <tr>
                  <th>#</th><th>Candidat</th><th>Score IA</th><th>Recommandation</th>
                  <th>Compétences trouvées / manquantes</th><th>Statut</th><th><span className="invisible">Détail</span></th>
                </tr>
              </thead>
              <tbody>
                {candidats.map((c) => <LigneCandidat key={c.candidatureId} offreId={id} candidat={c} rang={rang(c)} />)}
              </tbody>
            </table>
          </div>
        )}
      <p className="aide">
        Score = 100 × (0,6 × compétences requises + 0,2 × compétences souhaitées + 0,2 × expérience). L'IA classe, le recruteur décide.
      </p>
    </>
  )
}

function Filtres({ competences, surFiltre, actifs, children }) {
  const [saisie, setSaisie] = useState(SANS_FILTRE)
  const modifier = (e) => setSaisie({ ...saisie, [e.target.id]: e.target.value })

  return (
    <form className="carte filtres" onSubmit={(e) => { e.preventDefault(); surFiltre(saisie) }}>
      {children}
      <div>
        <label htmlFor="scoreMin">Score minimum</label>
        <input id="scoreMin" type="number" min={0} max={100} step="any" placeholder="ex. 50" value={saisie.scoreMin} onChange={modifier} />
      </div>
      <div>
        <label htmlFor="competence">Compétence</label>
        <select id="competence" value={saisie.competence} onChange={modifier}>
          <option value="">Toutes</option>
          {competences.map((c) => <option key={c}>{c}</option>)}
        </select>
      </div>
      <div>
        <label htmlFor="recommandation">Recommandation</label>
        <select id="recommandation" value={saisie.recommandation} onChange={modifier}>
          <option value="">Toutes</option>
          {Object.entries(RECOMMANDATIONS).map(([code, r]) => <option key={code} value={code}>{r.libelle}</option>)}
        </select>
      </div>
      <button className="bouton">Filtrer</button>
      {actifs && (
        <button type="button" className="lien" onClick={() => { setSaisie(SANS_FILTRE); surFiltre(SANS_FILTRE) }}>Effacer les filtres</button>
      )}
    </form>
  )
}

function LigneCandidat({ offreId, candidat: c, rang }) {
  const analyse = c.statutAnalyse === 'success'
  return (
    <tr>
      <td>{analyse ? rang : '—'}</td>
      <td>
        <strong>{c.candidat}</strong>
        {c.profil && <small>{[annees(c.profil.experience_annees), c.profil.niveau_etudes].filter(Boolean).join(' · ')}</small>}
      </td>
      <td>
        {analyse ? <Score valeur={c.scoreGlobal} recommandation={c.recommandation} />
          : c.statutAnalyse === 'failed' ? <strong className="rouge">{erreurIa(c.errorCode)}</strong>
            : <strong className="orange">Analyse en cours…</strong>}
      </td>
      <td><Recommandation code={c.recommandation} /></td>
      <td>
        {analyse && (
          <ul className="competences">
            {c.competencesTrouvees.map((n) => <li key={n} className="puce trouvee">{n}</li>)}
            {c.competencesManquantes.map((n) => <li key={n} className="puce manquante">{n}</li>)}
          </ul>
        )}
      </td>
      <td><Statut code={c.statutCandidature} /></td>
      <td>
        <Link className="fort" to={`/recruteur/candidats/${offreId}/${c.candidatureId}`} aria-label={`Détail de ${c.candidat}`}>Détail →</Link>
      </td>
    </tr>
  )
}
