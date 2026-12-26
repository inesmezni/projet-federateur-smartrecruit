// Petits composants d'affichage réutilisés dans plusieurs pages
import { Link } from 'react-router-dom'
import { RECOMMANDATIONS, STATUTS, experience, ilYA, initiales, score } from '../format'

export function Logo() {
  return <Link to="/" className="logo"><span aria-hidden="true">S</span>SmartRecruit</Link>
}

export function Avatar({ nom, grand = false }) {
  return <span className={`avatar ${grand ? 'grand' : ''}`} aria-hidden="true">{initiales(nom)}</span>
}

export function Message({ type = 'info', titre, children }) {
  return (
    <div className={`message ${type}`} role={type === 'erreur' ? 'alert' : 'status'}>
      {titre && <strong>{titre}</strong>}
      {children}
    </div>
  )
}

export function Chargement({ texte = 'Chargement…' }) {
  return <p className="chargement" role="status"><span className="roue" />{texte}</p>
}

export function Badge({ ton = 'gris', children }) {
  return <span className={`badge ${ton}`}>{children}</span>
}

export function Recommandation({ code }) {
  const r = RECOMMANDATIONS[code]
  return <Badge ton={r?.ton}>{r?.libelle || code || '—'}</Badge>
}

export function Statut({ code }) {
  const s = STATUTS[code]
  return <Badge ton={s?.ton}>{s?.libelle || code}</Badge>
}

// ton : gris, fonce (requises), trouvee ou manquante
export function Competences({ noms, ton = 'gris', vide = 'Aucune' }) {
  if (!noms?.length) return <span className="discret">{vide}</span>
  return <ul className="competences">{noms.map((n) => <li key={n} className={`puce ${ton}`}>{n}</li>)}</ul>
}

// Score coloré selon la recommandation, avec sa jauge
export function Score({ valeur, recommandation }) {
  const ton = RECOMMANDATIONS[recommandation]?.ton || 'gris'
  return (
    <div className={`score ${ton}`}>
      <strong>{score(valeur)}</strong><span className="sur"> / 100</span>
      <Jauge valeur={valeur} />
    </div>
  )
}

export function Jauge({ valeur }) {
  return <div className="jauge"><span style={{ width: `${valeur}%` }} /></div>
}

// Donnée courte dans un cadre gris : « Expérience minimale / 2 ans »
export function Info({ libelle, children }) {
  return <div className="info"><span>{libelle}</span><strong>{children}</strong></div>
}

export function CarteOffre({ offre }) {
  return (
    <article className="carte offre">
      <p className="ligne discret"><span>{experience(offre.experienceMin)}</span><span>{ilYA(offre.createdAt)}</span></p>
      <h3>{offre.titre}</h3>
      <Competences noms={offre.competencesRequises} />
      <Link className="fort" to={`/offres/${offre.id}`} aria-label={`Voir l'offre ${offre.titre}`}>Voir l'offre →</Link>
    </article>
  )
}
