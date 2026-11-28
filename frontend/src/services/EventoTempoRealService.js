import api from '../configs/axiosConfig';
import { obterSessao } from './authSession';

async function receberEventos(signal, aoReceber) {
  const { data } = await api.get('/eventos', {
    adapter: 'fetch',
    responseType: 'stream',
    headers: { Accept: 'text/event-stream' },
    signal
  });

  const leitor = data.pipeThrough(new TextDecoderStream()).getReader();
  let pendente = '';
  try {
    while (!signal.aborted) {
      const { value, done } = await leitor.read();
      if (done) break;

      const blocos = (pendente + value).split(/\r?\n\r?\n/);
      pendente = blocos.pop();
      for (const bloco of blocos) {
        const linhas = bloco.split(/\r?\n/);
        const evento = linhas.find(linha => linha.startsWith('event:'))?.slice(6).trim();
        if (evento && !signal.aborted) {
          const dados = linhas.filter(linha => linha.startsWith('data:'))
            .map(linha => linha.slice(5).replace(/^ /, '')).join('\n');
          aoReceber(evento, dados);
        }
      }
    }
  } finally {
    leitor.releaseLock();
  }
}

export function conectarEventos(aoReceber) {
  const controller = new AbortController();
  const usuarioId = obterSessao().usuario?.id;
  let reconexao;

  async function conectar() {
    try {
      await receberEventos(controller.signal, aoReceber);
    } catch (erro) {
      if (!controller.signal.aborted && erro.response?.status !== 401) {
        console.error('A conexão com as notificações foi interrompida.');
      }
    }
    if (!controller.signal.aborted && obterSessao().usuario?.id === usuarioId) {
      reconexao = setTimeout(conectar, 3000);
    }
  }

  void conectar();

  return () => {
    clearTimeout(reconexao);
    controller.abort();
  };
}
