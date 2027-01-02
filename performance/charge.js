// Test de charge k6 : des recruteurs consultent les offres et le classement des candidats
import http from 'k6/http';
import { check, sleep } from 'k6';

const API = 'http://frontend/api/v1';

export const options = {
  stages: [
    { duration: '20s', target: 20 },   // montée jusqu'à 20 utilisateurs
    { duration: '40s', target: 20 },   // charge constante
    { duration: '10s', target: 0 },    // descente
  ],
  // Le pipeline échoue si un seuil est dépassé
  thresholds: {
    http_req_failed: ['rate<0.01'],     // moins de 1 % d'erreurs
    http_req_duration: ['p(95)<500'],   // 95 % des réponses en moins de 500 ms
  },
};

// Une seule connexion, avec le compte de démonstration
export function setup() {
  const res = http.post(`${API}/auth/login`,
    JSON.stringify({ email: 'sarra.recruteur@smartrecruit.tn', motDePasse: 'Password123!' }),
    { headers: { 'Content-Type': 'application/json' } });
  check(res, { 'connexion réussie': (r) => r.status === 200 });
  return { token: res.json('token') };
}

export default function (data) {
  const auth = { headers: { Authorization: `Bearer ${data.token}` } };

  const offres = http.get(`${API}/offres`);
  check(offres, { 'liste des offres': (r) => r.status === 200 });

  const mes = http.get(`${API}/offres/mes`, auth);
  check(mes, { 'mes offres': (r) => r.status === 200 });

  const id = mes.json('0.id');
  const classement = http.get(`${API}/offres/${id}/classement`, { ...auth, tags: { name: 'classement' } });
  check(classement, { 'classement des candidats': (r) => r.status === 200 });

  sleep(1);
}
