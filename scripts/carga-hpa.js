// Teste de carga para demonstrar o HPA escalando (k6).
// O login é o endpoint mais "pesado" em CPU: cada chamada roda o BCrypt.
//
// Uso (sem instalar nada, via Docker; Git Bash):
//   docker run --rm -i -e BASE_URL=http://<host-do-load-balancer> \
//     -e SENHA=<senha-do-gestor> grafana/k6 run - < scripts/carga-hpa.js
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 20 }, // aquece
    { duration: '4m', target: 50 },  // pico: o HPA deve subir réplicas
    { duration: '30s', target: 0 },  // fim: o HPA desce depois da janela de estabilização
  ],
};

const BASE_URL = __ENV.BASE_URL;
const USUARIO = __ENV.USUARIO || 'gestor';
const SENHA = __ENV.SENHA || 'Senha@123';

export default function () {
  const login = http.post(
    `${BASE_URL}/auth/login`,
    JSON.stringify({ usuario: USUARIO, senha: SENHA }),
    { headers: { 'Content-Type': 'application/json' } },
  );
  check(login, { 'login 200': (r) => r.status === 200 });

  if (login.status === 200) {
    const token = login.json('token');
    http.get(`${BASE_URL}/ordens-servico?size=20`, {
      headers: { Authorization: `Bearer ${token}` },
    });
  }
}
