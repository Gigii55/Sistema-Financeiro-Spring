import axios from 'axios';
import { definirSessao, obterSessao } from '../services/authSession';

const hostLocal = window.location.hostname === '127.0.0.1' ? '127.0.0.1' : 'localhost';
const baseURL = import.meta.env.VITE_API_URL || `http://${hostLocal}:8080`;
const api = axios.create({ baseURL });
const auth = axios.create({
  baseURL,
  withCredentials: true,
  headers: { 'X-Auth-Request': '1' }
});

let renovacao;
let geracao = 0;

function renovar() {
  if (renovacao) return renovacao;

  const tentativa = geracao;
  const usuarioId = obterSessao().usuario?.id;
  renovacao = auth.post('/usuarios/refresh')
    .then(({ data }) => {
      if (tentativa !== geracao) return;
      if (usuarioId != null && usuarioId !== data.usuario.id) {
        geracao++;
        definirSessao(null);
        return;
      }
      definirSessao(data);
      return data.accessToken;
    })
    .catch(erro => {
      if (tentativa === geracao &&
          (!obterSessao().pronta || erro.response?.status === 401)) {
        geracao++;
        definirSessao(null);
      }
      throw erro;
    })
    .finally(() => {
      renovacao = undefined;
    });

  return renovacao;
}

export function restaurarAutenticacao() {
  localStorage.removeItem('usuario');
  if (!obterSessao().pronta) {
    void renovar().catch(() => {});
  }
}

export async function realizarLogin(email, senha) {
  const { data } = await auth.post('/usuarios/login', { email, senha });
  geracao++;
  definirSessao(data);
}

export async function realizarLogout() {
  await auth.post('/usuarios/logout');
  geracao++;
  definirSessao(null);
}

api.interceptors.request.use(config => {
  const { accessToken } = obterSessao();
  config.authGeracao = geracao;
  if (accessToken) {
    config.headers.set('Authorization', `Bearer ${accessToken}`);
  }
  return config;
});

api.interceptors.response.use(resposta => resposta, async erro => {
  const { config, response } = erro;
  if (response?.status !== 401 || !config || config.authRepetida ||
      config.signal?.aborted || config.authGeracao !== geracao ||
      !config.headers.get('Authorization')) {
    throw erro;
  }

  const atual = obterSessao().accessToken;
  // Outra requisição pode ter renovado o mesmo JWT enquanto esta aguardava resposta.
  const accessToken = atual && config.headers.get('Authorization') !== `Bearer ${atual}`
    ? atual : await renovar();

  if (!accessToken || config.signal?.aborted || config.authGeracao !== geracao) {
    throw erro;
  }

  config.authRepetida = true;
  return api(config);
});

export default api;
