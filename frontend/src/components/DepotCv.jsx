import { useState } from 'react'
import { Link } from 'react-router-dom'
import { mesCandidatures, postuler } from '../api/services'
import { Chargement, Competences, Message, Recommandation, Score } from './Commun'

const TAILLE_MAX = 5 * 1024 * 1024

function verifier(fichier) {
  if (!fichier) return 'Choisissez votre CV au format PDF.'
  if (!fichier.name.toLowerCase().endsWith('.pdf')) return 'Le CV doit être un fichier PDF.'
  if (fichier.size === 0) return 'Ce fichier est vide.'
  if (fichier.size > TAILLE_MAX) return 'Le CV ne doit pas dépasser 5 Mo.'
  return null
}

const taille = (octets) => (octets < 1024 * 1024
  ? `${Math.max(1, Math.round(octets / 1024))} Ko`
  : `${(octets / 1024 / 1024).toLocaleString('fr-FR', { maximumFractionDigits: 1 })} Mo`)

// Dépôt du CV puis affichage du score renvoyé par l'IA
export default function DepotCv({ offreId }) {
  const [fichier, setFichier] = useState(null)
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const [analyse, setAnalyse] = useState(null)
  const [survol, setSurvol] = useState(false)
  const [enregistreeSansScore, setEnregistreeSansScore] = useState(null)

  function choisir(nouveau) {
    if (!nouveau) return
    setFichier(nouveau)
    setErreur(verifier(nouveau))
  }

  function deposer(e) {
    e.preventDefault()
    setSurvol(false)
    if (!envoi) choisir(e.dataTransfer.files[0])
  }

  async function envoyer(e) {
    e.preventDefault()
    const probleme = verifier(fichier)
    setErreur(probleme)
    if (probleme) return

    setEnvoi(true)
    try {
      setAnalyse(await postuler(offreId, fichier))
    } catch (err) {
      // Si seule l'IA a échoué, le backend a quand même gardé la candidature : on le vérifie
      const candidatures = await mesCandidatures().catch(() => [])
      if (err.code !== 'CANDIDATURE_EXISTANTE' && candidatures.some((c) => c.offreId === offreId)) {
        setEnregistreeSansScore(err)
      } else {
        setErreur(err.message)
      }
    } finally {
      setEnvoi(false)
    }
  }

  if (analyse) {
    const { competences_trouvees, competences_manquantes } = analyse.resultat
    return (
      <section className="carte resultat">
        <Message type="succes" titre="Candidature envoyée">Le recruteur peut maintenant la consulter.</Message>
        <h2>Résultat de l'analyse</h2>
        <div className="ligne">
          <Score valeur={analyse.scoreGlobal} recommandation={analyse.recommandation} />
          <Recommandation code={analyse.recommandation} />
        </div>
        <h3>Compétences trouvées</h3>
        <Competences noms={competences_trouvees} ton="trouvee" />
        <h3>Compétences manquantes</h3>
        <Competences noms={competences_manquantes} ton="manquante" />
        <p className="discret">Ce score aide le recruteur à trier les CV. La décision lui appartient.</p>
        <Link className="fort" to="/mes-candidatures">Voir mes candidatures →</Link>
      </section>
    )
  }

  if (enregistreeSansScore) {
    return (
      <section className="carte">
        <Message type="attention">
          Votre candidature est enregistrée, mais l'analyse automatique a échoué :{' '}
          {enregistreeSansScore.status === 422
            ? 'le texte de votre CV est illisible (PDF scanné ?).'
            : 'le service d\'analyse ne répond pas pour le moment.'}
          {' '}Le recruteur voit votre candidature et peut consulter votre CV.
        </Message>
      </section>
    )
  }

  return (
    <form className="carte" onSubmit={envoyer} noValidate>
      <h2>Postuler à cette offre</h2>
      <label className={`depot ${survol ? 'survol' : ''}`} onDrop={deposer}
        onDragOver={(e) => { e.preventDefault(); setSurvol(true) }} onDragLeave={() => setSurvol(false)}>
        <input id="cv" type="file" accept="application/pdf,.pdf" disabled={envoi}
          onChange={(e) => { choisir(e.target.files[0]); e.target.value = '' }} />
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 16V4m-5 5 5-5 5 5M3 16v4h18v-4" /></svg>
        <strong>Déposez votre CV ici</strong>
        <span>PDF uniquement · 5 Mo maximum</span>
      </label>
      {fichier && (
        <div className="fichier">
          <span className="pdf" aria-hidden="true">PDF</span>
          <div><strong>{fichier.name}</strong><span>{taille(fichier.size)}{!erreur && " · prêt à l'envoi"}</span></div>
          {!envoi && (
            <button type="button" aria-label="Retirer ce fichier" onClick={() => { setFichier(null); setErreur(null) }}>✕</button>
          )}
        </div>
      )}
      {erreur && <Message type="erreur">{erreur}</Message>}
      {envoi
        ? <Chargement texte="Analyse de votre CV en cours, quelques secondes…" />
        : <button className="bouton large">Envoyer ma candidature</button>}
      <p className="aide">Votre CV sera analysé automatiquement. Le score tient compte de vos compétences et de votre expérience.</p>
    </form>
  )
}
