import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { analyses, classement, relancerAnalyse, telechargerCv, trouverOffre } from '../api/services'
import BoutonsStatut from '../components/BoutonsStatut'
import { Avatar, Chargement, Competences, Info, Jauge, Message, Recommandation, Score, Statut } from '../components/Commun'
import { annees, dateHeure, erreurIa, ratio, score } from '../format'
import { useChargement } from '../useChargement'

export default function CandidatDetail() {
  const { id, candidatureId } = useParams()
  const [relance, setRelance] = useState(false)
  const [erreurRelance, setErreurRelance] = useState(null)

  // Le backend n'a pas de route « une candidature » : le nom et le statut viennent du classement
  const { donnees, erreur, recharger } = useChargement(async () => {
    const [offre, candidats, historique] = await Promise.all([trouverOffre(id), classement(id), analyses(candidatureId)])
    return { offre, historique, candidat: candidats.find((c) => c.candidatureId === candidatureId) }
  }, [id, candidatureId])

  if (!donnees) return erreur ? <Message type="erreur">{erreur.message}</Message> : <Chargement />

  const { offre, candidat, historique } = donnees
  if (!candidat) return <Message type="erreur">Ce candidat n'a pas postulé à cette offre.</Message>

  const derniere = historique[0]
  const reussie = derniere?.status === 'success'

  async function relancer() {
    // Le classement utilise la dernière analyse : un échec remplacerait le score actuel
    const question = "Relancer l'analyse ? Le nouveau résultat remplacera le score actuel, même si l'analyse échoue."
    if (reussie && !window.confirm(question)) return
    setErreurRelance(null)
    setRelance(true)
    try {
      await relancerAnalyse(candidatureId)
    } catch (err) {
      setErreurRelance(err.message)
    }
    await recharger() // un échec de l'IA est aussi enregistré dans l'historique
    setRelance(false)
  }

  return (
    <>
      <Link to={`/recruteur/candidats/${id}`} className="retour">← Candidats — {offre.titre}</Link>
      <section className="carte identite">
        <Avatar nom={candidat.candidat} grand />
        <div>
          <h1>{candidat.candidat}</h1>
          {derniere && <p className="discret">Dernière analyse le {dateHeure(derniere.createdAt)}</p>}
        </div>
        <div className="actions">
          <Statut code={candidat.statutCandidature} />
          <BoutonsStatut candidatureId={candidatureId} statut={candidat.statutCandidature} surChangement={recharger} />
        </div>
      </section>

      {!derniere && <Message type="attention">Analyse en cours : aucun résultat pour le moment.</Message>}
      {derniere?.status === 'failed' && <Message type="erreur">{erreurIa(derniere.errorCode)}. Consultez le CV ou relancez l'analyse.</Message>}

      <div className="colonnes-detail">
        <div>
          {reussie && <Profil resultat={derniere.resultat} offre={offre} />}
          <Cv candidatureId={candidatureId} />
        </div>
        <div>
          {reussie && <DetailScore analyse={derniere} offre={offre} />}
          <section className="carte">
            <div className="ligne">
              <h2>Historique des analyses</h2>
              <button className="bouton petit secondaire" onClick={relancer} disabled={relance}>Relancer l'analyse</button>
            </div>
            {relance && <Chargement texte="Analyse du CV en cours…" />}
            {erreurRelance && <Message type="erreur">{erreurRelance}</Message>}
            <ul className="historique">
              {historique.map((a) => (
                <li key={a.id}>{dateHeure(a.createdAt)} : {a.status === 'success' ? `${score(a.scoreGlobal)} / 100` : erreurIa(a.errorCode)}</li>
              ))}
            </ul>
          </section>
          {reussie && (
            <section className="reponse-ia">
              <h2>Réponse du micro-service — POST /predict</h2>
              <pre tabIndex={0}>{JSON.stringify(derniere.resultat, null, 2)}</pre>
            </section>
          )}
        </div>
      </div>
    </>
  )
}

function Profil({ resultat, offre }) {
  const profil = resultat.profil_extrait
  const type = (nom) => (offre.competencesRequises.includes(nom) ? ' (requise)' : offre.competencesSouhaitees.includes(nom) ? ' (souhaitée)' : '')
  return (
    <section className="carte">
      <h2>Profil extrait par l'IA</h2>
      <div className="infos">
        <Info libelle="E-mail">{profil.email || 'Non trouvé'}</Info>
        <Info libelle="Expérience">{annees(profil.experience_annees)}</Info>
        <Info libelle="Niveau d'études">{profil.niveau_etudes || 'Non trouvé'}</Info>
      </div>
      <h3>Compétences trouvées</h3>
      <Competences noms={resultat.competences_trouvees} ton="trouvee" />
      <h3>Compétences manquantes</h3>
      <Competences noms={resultat.competences_manquantes.map((n) => n + type(n))} ton="manquante" />
    </section>
  )
}

function DetailScore({ analyse, offre }) {
  const { detail_score: d, competences_manquantes: manquantes, profil_extrait: profil } = analyse.resultat

  // « 5/6 », seulement si l'offre n'a pas changé depuis l'analyse
  const compte = (competences, valeur) => {
    const trouvees = competences.filter((c) => !manquantes.includes(c)).length
    return competences.length > 0 && Math.abs(trouvees / competences.length - valeur) < 0.01 ? `${trouvees}/${competences.length} · ` : ''
  }
  const lignes = [
    ['Compétences requises', '0,6', d.competences_requises, compte(offre.competencesRequises, d.competences_requises)],
    ['Compétences souhaitées', '0,2', d.competences_souhaitees, compte(offre.competencesSouhaitees, d.competences_souhaitees)],
    ['Expérience', '0,2', d.experience, `${annees(profil.experience_annees)} · `],
  ]

  return (
    <section className="carte">
      <div className="ligne">
        <div>
          <h2>Score d'adéquation</h2>
          <p className="discret">Analysé en {score(analyse.latencyMs / 1000)} s · modèle {analyse.modelVersion}</p>
        </div>
        <Recommandation code={analyse.recommandation} />
      </div>
      <div className="grand-score"><Score valeur={analyse.scoreGlobal} recommandation={analyse.recommandation} /></div>
      {lignes.map(([libelle, poids, valeur, precision]) => (
        <div className="critere" key={libelle}>
          <p className="ligne"><span>{libelle} <span className="discret">(× {poids})</span></span><strong>{precision}{ratio(valeur)}</strong></p>
          <Jauge valeur={valeur * 100} />
        </div>
      ))}
      <p className="formule">
        100 × (0,6 × {ratio(d.competences_requises)} + 0,2 × {ratio(d.competences_souhaitees)} + 0,2 × {ratio(d.experience)}) ≈ {score(analyse.scoreGlobal)}.
        {' '}Seuils : ≥ 80 Prioritaire · 50 à 79,9 À étudier · &lt; 50 Non adapté.
      </p>
    </section>
  )
}

// Le token part dans un en-tête : on télécharge le PDF avant de l'afficher
function Cv({ candidatureId }) {
  const [url, setUrl] = useState(null)
  const [erreur, setErreur] = useState(null)

  useEffect(() => {
    let adresse
    let annule = false
    telechargerCv(candidatureId)
      .then((pdf) => {
        if (annule) return
        adresse = URL.createObjectURL(pdf)
        setUrl(adresse)
      })
      .catch((err) => { if (!annule) setErreur(err.message) })
    return () => {
      annule = true
      if (adresse) URL.revokeObjectURL(adresse)
    }
  }, [candidatureId])

  return (
    <section className="carte">
      <div className="ligne">
        <h2>CV du candidat</h2>
        {url && <a className="fort" href={url} target="_blank" rel="noreferrer">Ouvrir le PDF ↗</a>}
      </div>
      {url ? <iframe className="lecteur" src={url} title="CV du candidat" />
        : erreur ? <Message type="attention">{erreur}</Message> : <Chargement />}
    </section>
  )
}
