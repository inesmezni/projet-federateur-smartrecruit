import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { listerOffres } from '../api/services'
import { CarteOffre, Chargement, Message } from '../components/Commun'
import { useChargement } from '../useChargement'

// Ignore la casse et les accents : « developpeur » trouve « Développeur »
const simplifier = (texte) => texte.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()

function correspond(offre, recherche) {
  const texte = simplifier([offre.titre, ...offre.competencesRequises, ...offre.competencesSouhaitees].join(' '))
  return simplifier(recherche).split(/\s+/).every((mot) => texte.includes(mot))
}

export default function Offres() {
  const { donnees: offres, erreur, chargement } = useChargement(listerOffres)
  const [parametres, setParametres] = useSearchParams()
  const recherche = parametres.get('q') || ''
  const [saisie, setSaisie] = useState(recherche)
  const visibles = offres?.filter((o) => correspond(o, recherche)) || []

  function rechercher(e) {
    e.preventDefault()
    setParametres(saisie.trim() ? { q: saisie.trim() } : {})
  }

  function toutAfficher() {
    setSaisie('')
    setParametres({})
  }

  return (
    <>
      <h1>Offres d'emploi</h1>
      <form className="recherche" onSubmit={rechercher} role="search">
        <input aria-label="Poste ou compétence" placeholder="Poste ou compétence (ex. Spring Boot)"
          value={saisie} onChange={(e) => setSaisie(e.target.value)} />
        <button className="bouton">Rechercher</button>
      </form>
      {recherche && offres && (
        <p className="discret">
          {visibles.length} résultat{visibles.length > 1 ? 's' : ''} pour « {recherche} »{' '}
          <button className="lien" onClick={toutAfficher}>Tout afficher</button>
        </p>
      )}
      {chargement && <Chargement />}
      {erreur && <Message type="erreur">{erreur.message}</Message>}
      {offres?.length === 0 && <Message>Aucune offre n'est ouverte pour le moment.</Message>}
      <div className="grille">{visibles.map((o) => <CarteOffre key={o.id} offre={o} />)}</div>
    </>
  )
}
