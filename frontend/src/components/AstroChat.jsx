import { useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Button } from 'primereact/button';
import api from '../configs/axiosConfig';
import './AstroChat.css';

const sugestoes = [
  'Quanto gastei neste mês?',
  'Qual categoria representa meus maiores gastos?',
  'Qual é a minha situação financeira atual?',
  'Como posso economizar?',
  'Como posso organizar melhor minhas finanças?',
];
const limiteMensagem = 1000;

function mensagemDeErro(erro) {
  switch (erro.response?.status) {
    case 400: return 'A mensagem ou o histórico excede o limite da conversa.';
    case 401: return 'Sua sessão expirou. Entre novamente para continuar.';
    case 429: return 'O limite de consultas com IA foi atingido. Tente novamente mais tarde.';
    case 502:
    case 503: return 'O Astro IA está indisponível no momento. Tente novamente mais tarde.';
    case 504: return 'O Astro IA demorou para responder. Tente novamente.';
    default: return erro.code === 'ECONNABORTED'
      ? 'O Astro IA demorou para responder. Tente novamente.'
      : 'Não foi possível enviar a mensagem. Tente novamente.';
  }
}

export default function AstroChat() {
  const [aberto, setAberto] = useState(false);
  const [historico, setHistorico] = useState([]);
  const [rascunho, setRascunho] = useState('');
  const [pendente, setPendente] = useState('');
  const [erro, setErro] = useState('');
  const requisicao = useRef(null);
  const mensagens = useRef(null);
  const entrada = useRef(null);
  const botao = useRef(null);

  useEffect(() => () => requisicao.current?.abort(), []);

  useEffect(() => {
    if (aberto) entrada.current?.focus();
  }, [aberto]);

  useEffect(() => {
    const lista = mensagens.current;
    if (lista) lista.scrollTop = lista.scrollHeight;
  }, [aberto, historico, pendente, erro]);

  async function enviar(texto) {
    const mensagem = texto.trim();
    if (!mensagem || mensagem.length > limiteMensagem || requisicao.current) return;

    const controle = new AbortController();
    requisicao.current = controle;
    setRascunho('');
    setErro('');
    setPendente(mensagem);
    try {
      const { data } = await api.post('/astro-chat', {
        mensagem,
        historico: historico.slice(-4),
      }, { signal: controle.signal, timeout: 45000 });
      if (!controle.signal.aborted) {
        setHistorico(anterior => [...anterior, { pergunta: mensagem, resposta: data.resposta }]);
      }
    } catch (falha) {
      if (!controle.signal.aborted) {
        setErro(mensagemDeErro(falha));
        setRascunho(mensagem);
      }
    } finally {
      if (requisicao.current === controle) {
        requisicao.current = null;
        setPendente('');
      }
    }
  }

  function limpar() {
    requisicao.current?.abort();
    requisicao.current = null;
    setHistorico([]);
    setPendente('');
    setRascunho('');
    setErro('');
    entrada.current?.focus();
  }

  function recolher() {
    setAberto(false);
    requestAnimationFrame(() => botao.current?.focus());
  }

  function fechar() {
    limpar();
    recolher();
  }

  return createPortal(
    <div className="astro-chat">
      {aberto ? (
        <section className="astro-chat__janela" aria-labelledby="astro-chat-titulo" onKeyDown={evento => {
          if (evento.key === 'Escape') recolher();
        }}>
          <header className="astro-chat__cabecalho">
            <h2 id="astro-chat-titulo">Astro IA</h2>
            <Button type="button" icon="pi pi-trash" text aria-label="Limpar conversa" title="Limpar conversa" onClick={limpar} />
            <Button type="button" icon="pi pi-minus" text aria-label="Minimizar chat" title="Minimizar chat" onClick={recolher} />
            <Button type="button" icon="pi pi-times" text aria-label="Fechar chat" title="Fechar chat" onClick={fechar} />
          </header>
          <div className="astro-chat__mensagens" ref={mensagens} role="log" aria-label="Mensagens do chat">
            {!historico.length && !pendente && !erro && (
              <div className="astro-chat__sugestoes">
                {sugestoes.map(sugestao => (
                  <Button key={sugestao} type="button" label={sugestao} outlined onClick={() => void enviar(sugestao)} />
                ))}
              </div>
            )}
            {historico.map(({ pergunta, resposta }, indice) => (
              <div className="astro-chat__turno" key={indice}>
                <p className="astro-chat__usuario"><strong>Você</strong>{pergunta}</p>
                <p className="astro-chat__resposta"><strong>Astro IA</strong>{resposta}</p>
              </div>
            ))}
            {pendente && <>
              <p className="astro-chat__usuario"><strong>Você</strong>{pendente}</p>
              <p className="astro-chat__resposta" role="status">
                <i className="pi pi-spin pi-spinner" aria-hidden="true" /> Astro IA está respondendo…
              </p>
            </>}
            {erro && <p className="astro-chat__erro" role="alert">{erro}</p>}
          </div>
          <form className="astro-chat__form" onSubmit={evento => {
            evento.preventDefault();
            void enviar(rascunho);
          }}>
            <input ref={entrada} aria-label="Mensagem para o Astro IA" placeholder="Digite sua pergunta"
              value={rascunho} maxLength={limiteMensagem} readOnly={Boolean(pendente)}
              onChange={evento => setRascunho(evento.target.value)} />
            <Button type="submit" icon="pi pi-send" aria-label="Enviar mensagem" disabled={!rascunho.trim() || Boolean(pendente)} />
          </form>
          <small className="astro-chat__aviso">Evite enviar dados pessoais ou credenciais.</small>
        </section>
      ) : (
        <Button ref={botao} className="astro-chat__abrir" type="button" icon="pi pi-comments"
          label="Astro IA" aria-label="Abrir Astro IA" onClick={() => setAberto(true)} />
      )}
    </div>,
    document.body
  );
}
