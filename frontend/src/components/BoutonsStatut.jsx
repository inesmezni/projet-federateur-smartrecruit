import { useState } from 'react'
import { changerStatut } from '../api/services'

const CHOIX = [
  { statut: 'SHORTLIST', texte: 'Ajouter à la shortlist', style: 'vert' },
  { statut: 'REFUSE', texte: 'Refuser', style: 'danger' },
  { statut: 'EN_ATTENTE', texte: 'Remettre en attente', style: 'secondaire' },
]

// Décision du recruteur : propose les statuts autres que le statut actuel
export default function BoutonsStatut({ candidatureId, statut, surChangement }) {
  const [envoi, setEnvoi] = useState(false)
  const [erreur, setErreur] = useState(null)

  async function changer(nouveau) {
    setEnvoi(true)
    setErreur(null)
    try {
      await changerStatut(candidatureId, nouveau)
      await surChangement()
    } catch (err) {
      setErreur(err.message)
    } finally {
      setEnvoi(false)
    }
  }

  return (
    <>
      {CHOIX.filter((c) => c.statut !== statut).map((c) => (
        <button key={c.statut} className={`bouton ${c.style}`} disabled={envoi} onClick={() => changer(c.statut)}>
          {c.texte}
        </button>
      ))}
      {erreur && <p className="erreur-champ" role="alert">{erreur}</p>}
    </>
  )
}
