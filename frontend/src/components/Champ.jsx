// Champ de formulaire : libellé, saisie, aide et erreur
export default function Champ({ id, libelle, valeur, surSaisie, erreur, aide, multiligne = false, ...options }) {
  const Saisie = multiligne ? 'textarea' : 'input'
  return (
    <div>
      <label htmlFor={id}>{libelle}</label>
      <Saisie id={id} value={valeur} onChange={(e) => surSaisie(e.target.value)} aria-invalid={Boolean(erreur)}
        aria-describedby={erreur ? `${id}-erreur` : undefined} {...options} />
      {aide && <p className="aide">{aide}</p>}
      {erreur && <p className="erreur-champ" id={`${id}-erreur`}>{erreur}</p>}
    </div>
  )
}
