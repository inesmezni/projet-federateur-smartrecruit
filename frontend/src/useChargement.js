import { useCallback, useEffect, useRef, useState } from 'react'

// Charge des données à l'affichage d'une page : { donnees, erreur, chargement, recharger }
// deps : valeurs qui déclenchent un nouveau chargement quand elles changent
export function useChargement(charger, deps = []) {
  const [etat, setEtat] = useState({ donnees: null, erreur: null, chargement: true })
  const numero = useRef(0)

  // eslint-disable-next-line react-hooks/exhaustive-deps
  const recharger = useCallback(async () => {
    const n = ++numero.current
    setEtat((e) => ({ ...e, erreur: null, chargement: true }))
    try {
      const donnees = await charger()
      // Une réponse en retard ne doit pas remplacer une plus récente
      if (n === numero.current) setEtat({ donnees, erreur: null, chargement: false })
    } catch (erreur) {
      if (n === numero.current) setEtat({ donnees: null, erreur, chargement: false })
    }
  }, deps)

  useEffect(() => {
    recharger()
    return () => { numero.current++ }
  }, [recharger])

  return { ...etat, recharger }
}
