import { Navigate, Route, Routes } from 'react-router-dom'
import RouteProtegee from './auth/RouteProtegee'
import { EspaceRecruteur, SitePublic } from './components/Mises'
import Accueil from './pages/Accueil'
import Authentification from './pages/Authentification'
import CandidatDetail from './pages/CandidatDetail'
import Classement, { PremierClassement } from './pages/Classement'
import MesCandidatures from './pages/MesCandidatures'
import MesOffres from './pages/MesOffres'
import OffreDetail from './pages/OffreDetail'
import Offres from './pages/Offres'

export default function App() {
  return (
    <Routes>
      <Route path="/connexion" element={<Authentification key="connexion" />} />
      <Route path="/inscription" element={<Authentification key="inscription" inscription />} />

      <Route element={<SitePublic />}>
        <Route path="/" element={<Accueil />} />
        <Route path="/offres" element={<Offres />} />
        <Route path="/offres/:id" element={<OffreDetail />} />
        <Route element={<RouteProtegee role="CANDIDAT" />}>
          <Route path="/mes-candidatures" element={<MesCandidatures />} />
        </Route>
        <Route path="*" element={<h1>Page introuvable</h1>} />
      </Route>

      <Route element={<RouteProtegee role="RECRUTEUR" />}>
        <Route element={<EspaceRecruteur />}>
          <Route path="/recruteur" element={<Navigate to="/recruteur/offres" replace />} />
          <Route path="/recruteur/offres" element={<MesOffres />} />
          <Route path="/recruteur/candidats" element={<PremierClassement />} />
          <Route path="/recruteur/candidats/:id" element={<Classement />} />
          <Route path="/recruteur/candidats/:id/:candidatureId" element={<CandidatDetail />} />
        </Route>
      </Route>
    </Routes>
  )
}
