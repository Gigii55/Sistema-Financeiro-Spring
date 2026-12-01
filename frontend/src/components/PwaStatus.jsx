import { useEffect, useState } from 'react';
import './PwaStatus.css';

export default function PwaStatus() {
  const [online, setOnline] = useState(() => navigator.onLine);
  const [promptInstalacao, setPromptInstalacao] = useState(null);

  useEffect(() => {
    const atualizarConexao = () => setOnline(navigator.onLine);
    const oferecerInstalacao = (evento) => {
      evento.preventDefault();
      setPromptInstalacao(evento);
    };
    const concluirInstalacao = () => setPromptInstalacao(null);

    window.addEventListener('online', atualizarConexao);
    window.addEventListener('offline', atualizarConexao);
    window.addEventListener('beforeinstallprompt', oferecerInstalacao);
    window.addEventListener('appinstalled', concluirInstalacao);

    return () => {
      window.removeEventListener('online', atualizarConexao);
      window.removeEventListener('offline', atualizarConexao);
      window.removeEventListener('beforeinstallprompt', oferecerInstalacao);
      window.removeEventListener('appinstalled', concluirInstalacao);
    };
  }, []);

  function instalar() {
    setPromptInstalacao(null);
    void promptInstalacao.prompt().catch(() => {});
  }

  return (
    <div className="pwa-status">
      <div role="status" className="pwa-status__conexao">
        {!online && <p>Você está sem conexão. Reconecte-se para acessar seus dados e usar o Astro IA.</p>}
      </div>
      {online && promptInstalacao && (
        <button type="button" className="pwa-status__instalar" onClick={instalar}>
          <i className="pi pi-download" aria-hidden="true" /> Instalar Astrotech
        </button>
      )}
    </div>
  );
}
