import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { listerOffres, premierClassement } from '../api/services'
import { useAuth } from '../auth/AuthContext'
import { CarteOffre, Chargement, Message } from '../components/Commun'
import { RECOMMANDATIONS, score } from '../format'
import { useChargement } from '../useChargement'

const ETAPES = [
  ['Le candidat dépose son CV', 'Un PDF sur l\'offre de son choix, sans formulaire interminable.'],
  ["L'IA analyse le CV", 'Compétences, expérience et diplôme extraits, puis un score sur 100 calculé selon l\'offre.'],
  ['Le recruteur décide', 'Il voit les candidats classés, les compétences trouvées et manquantes, et construit sa shortlist.'],
]

// Illustration pour les visiteurs : les vrais candidats ne doivent pas être publics
const EXEMPLE = [
  { nom: 'Candidat A', competences: 'Java · Spring Boot · Docker', score: 86, ton: 'vert' },
  { nom: 'Candidat B', competences: 'Java · Spring Boot · Git', score: '79,8', ton: 'orange' },
  { nom: 'Candidat C', competences: 'PHP · MySQL', score: 31, ton: 'rouge' },
]

export default function Accueil() {
  const [recherche, setRecherche] = useState('')
  const naviguer = useNavigate()
  const { hash, key } = useLocation()
  const { donnees: offres, erreur, chargement } = useChargement(listerOffres)

  // Lien « Comment ça marche » du bandeau
  useEffect(() => {
    if (hash) document.getElementById(hash.slice(1))?.scrollIntoView()
  }, [hash, key])

  function rechercher(e) {
    e.preventDefault()
    naviguer(`/offres?q=${encodeURIComponent(recherche.trim())}`)
  }

  return (
    <>
      <section className="heros">
        <div>
          <span className="badge accent">Pré-tri des CV assisté par IA</span>
          <h1>Le bon profil, sans lire 150 CV un par un.</h1>
          <p>
            Publiez vos offres, recevez les candidatures : SmartRecruit extrait les compétences de chaque CV
            et calcule un score d'adéquation explicable. Le recruteur garde la décision.
          </p>
          <form className="recherche" onSubmit={rechercher} role="search">
            <input aria-label="Poste ou compétence" placeholder="Poste ou compétence (ex. Spring Boot)"
              value={recherche} onChange={(e) => setRecherche(e.target.value)} />
            <button className="bouton">Rechercher</button>
          </form>
        </div>
        <Apercu />
      </section>

      <section id="comment-ca-marche">
        <h2 className="titre">Comment ça marche</h2>
        <div className="grille">
          {ETAPES.map(([titre, texte], i) => (
            <article className="carte etape" key={titre}>
              <span>0{i + 1}</span><h3>{titre}</h3><p>{texte}</p>
            </article>
          ))}
        </div>
      </section>

      <section>
        <div className="ligne">
          <h2 className="titre">Offres récentes</h2>
          <Link className="fort" to="/offres">Voir toutes les offres →</Link>
        </div>
        {chargement && <Chargement />}
        {erreur && <Message type="erreur">{erreur.message}</Message>}
        {offres?.length === 0 && <Message>Aucune offre n'est ouverte pour le moment.</Message>}
        <div className="grille">{offres?.slice(0, 3).map((o) => <CarteOffre key={o.id} offre={o} />)}</div>
      </section>
    </>
  )
}

// Recruteur connecté : ses trois meilleurs candidats ; sinon l'exemple
function Apercu() {
  const { utilisateur } = useAuth()
  const estRecruteur = utilisateur?.role === 'RECRUTEUR'
  const { donnees, chargement } = useChargement(async () => (estRecruteur ? premierClassement() : null), [estRecruteur])

  if (estRecruteur && chargement) return <div className="apercu"><Chargement /></div>

  const analyses = donnees?.candidats.filter((c) => c.statutAnalyse === 'success').slice(0, 3) || []
  const reel = analyses.length > 0
  const lignes = reel
    ? analyses.map((c) => ({
      id: c.candidatureId,
      nom: c.candidat,
      competences: c.competencesTrouvees.slice(0, 3).join(' · '),
      score: score(c.scoreGlobal),
      ton: RECOMMANDATIONS[c.recommandation]?.ton,
    }))
    : EXEMPLE

  return (
    <div className="apercu">
      <p>{reel ? `Vos meilleurs candidats — ${donnees.offre.titre}` : 'Exemple — Développeur Java Spring Boot'}</p>
      {lignes.map((c) => (
        <div key={c.id || c.nom}>
          <span><strong>{c.nom}</strong>{c.competences}</span>
          <b className={c.ton}>{c.score}</b>
        </div>
      ))}
      {reel && <Link className="fort" to={`/recruteur/candidats/${donnees.offre.id}`}>Voir le classement →</Link>}
    </div>
  )
}
