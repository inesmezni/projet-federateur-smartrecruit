import { useEffect, useRef, useState } from 'react'
import { creerOffre, modifierOffre } from '../api/services'
import Champ from './Champ'
import { Message } from './Commun'

// "Java, Spring Boot" → ["Java", "Spring Boot"]
const enListe = (texte) => texte.split(',').map((c) => c.trim()).filter(Boolean)

// Création (sans offre) ou modification (avec offre), sous la liste des offres
export default function OffreFormulaire({ offre, surFin, surAnnulation }) {
  const [saisie, setSaisie] = useState({
    titre: offre?.titre || '',
    description: offre?.description || '',
    experienceMin: String(offre?.experienceMin ?? 0),
    requises: offre?.competencesRequises.join(', ') || '',
    souhaitees: offre?.competencesSouhaitees.join(', ') || '',
  })
  const [erreur, setErreur] = useState(null)
  const [envoi, setEnvoi] = useState(false)
  const formulaire = useRef(null)

  // Le formulaire s'ouvre en bas de page : on y amène l'utilisateur
  useEffect(() => {
    formulaire.current.scrollIntoView({ block: 'center' })
    formulaire.current.querySelector('input').focus({ preventScroll: true })
  }, [])

  const champ = (nom, nomBackend = nom) => ({
    id: nom,
    valeur: saisie[nom],
    surSaisie: (valeur) => setSaisie({ ...saisie, [nom]: valeur }),
    // Le backend nomme « competencesRequises[0] » l'erreur d'une compétence précise de la liste
    erreur: Object.entries(erreur?.details || {}).find(([cle]) => cle.split('[')[0] === nomBackend)?.[1],
  })

  async function envoyer(e) {
    e.preventDefault()
    const competencesRequises = enListe(saisie.requises)
    if (competencesRequises.length === 0) {
      setErreur({ message: 'Données invalides', details: { competencesRequises: 'Indiquez au moins une compétence requise' } })
      return
    }
    setErreur(null)
    setEnvoi(true)
    const donnees = {
      titre: saisie.titre,
      description: saisie.description,
      experienceMin: Number(saisie.experienceMin),
      competencesRequises,
      competencesSouhaitees: enListe(saisie.souhaitees),
    }
    try {
      await (offre ? modifierOffre(offre.id, donnees) : creerOffre(donnees))
      surFin()
    } catch (err) {
      setErreur(err)
      setEnvoi(false)
    }
  }

  return (
    <form className="carte formulaire" onSubmit={envoyer} ref={formulaire}>
      <h2>{offre ? "Modifier l'offre" : 'Nouvelle offre'}</h2>
      <div className="champs">
        <Champ libelle="Titre du poste *" required minLength={5} maxLength={150} placeholder="ex. Développeur Java" {...champ('titre')} />
        <Champ libelle="Expérience minimale (années)" type="number" min={0} max={40} required {...champ('experienceMin')} />
        <Champ libelle="Compétences requises * (au moins une)" required placeholder="Java, Spring Boot, PostgreSQL"
          aide="Séparées par des virgules" {...champ('requises', 'competencesRequises')} />
        <Champ libelle="Compétences souhaitées" placeholder="React, Kubernetes"
          aide="Facultatif, séparées par des virgules" {...champ('souhaitees', 'competencesSouhaitees')} />
      </div>
      <Champ libelle="Description" multiligne rows={4} maxLength={5000} {...champ('description')} />
      {offre && <p className="aide">Les CV déjà analysés gardent leur score actuel après la modification.</p>}
      {erreur && <Message type="erreur">{erreur.message}</Message>}
      <div className="actions fin">
        <button type="button" className="bouton secondaire" onClick={surAnnulation}>Annuler</button>
        <button className="bouton" disabled={envoi}>{envoi ? 'Enregistrement…' : offre ? 'Enregistrer' : "Publier l'offre"}</button>
      </div>
    </form>
  )
}
