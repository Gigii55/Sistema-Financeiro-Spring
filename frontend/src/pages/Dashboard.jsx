import useAuth from '../services/useAuth';
import { conectarEventos } from '../services/EventoTempoRealService';
import { Avatar } from 'primereact/avatar';
import { Button } from 'primereact/button';
import { Card } from 'primereact/card';
import { Chart } from 'primereact/chart';
import { Column } from 'primereact/column';
import { DataTable } from 'primereact/datatable';
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { opcoesGrafico } from './js/configuracaoGraficos';
import { calcularResumo } from './js/dashBoardCalculos';
import { formatarData, formatarMoeda } from './js/formatadores';

import Sidebar from '../components/Sidebar';
import TransacaoService from '../services/TransacaoService';
import CarteiraServices from '../services/CarteiraServices';
import AnaliseFinanceiraService from '../services/AnaliseFinanceiraService';
import './style/Dashboard.css';

const transacaoService = new TransacaoService();
const carteiraService = new CarteiraServices();
const analiseFinanceiraService = new AnaliseFinanceiraService();

function formatarDataLocal(data) {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

function ResultadoAnalise({ texto }) {
  const secoes = texto.split(/^##\s+/m).map((secao) => secao.trim()).filter(Boolean);
  return <div className="ia-resultado">{secoes.map((secao) => {
    const [titulo, ...conteudo] = secao.split('\n');
    return <div className="ia-secao" key={titulo}><h3>{titulo}</h3><p>{conteudo.join('\n').trim()}</p></div>;
  })}</div>;
}

function Dashboard() {

  const navigate = useNavigate();

  const [transacoes, setTransacoes] = useState([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');
  const [transacoesPagina, setTransacoesPagina] = useState([]);
  const [carregandoTabela, setCarregandoTabela] = useState(true);
  const [totalRegistros, setTotalRegistros] = useState(0);
  const [lazyState, setLazyState] = useState({first: 0,rows: 5,page: 0});
  const { usuario } = useAuth();
  const [filtroTipo, setFiltroTipo] = useState('');
  const [dataInicio, setDataInicio] = useState('');
  const [dataFim, setDataFim] = useState('');
  const [carteiras, setCarteiras] = useState([]);
  const [carteiraSelecionada, setCarteiraSelecionada] = useState('');
  const hoje = new Date();
  const [periodoIA, setPeriodoIA] = useState({
    dataInicio: formatarDataLocal(new Date(hoje.getFullYear(), hoje.getMonth(), 1)),
    dataFim: formatarDataLocal(hoje)
  });
  const [analiseIA, setAnaliseIA] = useState(null);
  const [carregandoIA, setCarregandoIA] = useState(false);
  const [erroIA, setErroIA] = useState('');

useEffect(() => {
  async function carregarCarteiras() {
    try {
      const resposta = await carteiraService.buscarTodos();
      const lista = resposta.data;

      setCarteiras(lista);

      const chave = `carteiraSelecionada_${usuario.id}`;
      const carteiraSalva = localStorage.getItem(chave);

      const carteiraExiste = lista.some(
        (carteira) => carteira.id === carteiraSalva
      );

      if (carteiraSalva === 'todas') {
        setCarteiraSelecionada('');
      } else if (carteiraExiste) {
        setCarteiraSelecionada(carteiraSalva);
      } else if (lista.length > 0) {
        setCarteiraSelecionada(lista[0].id);
      }

    } catch (erro) {
      console.error('Erro ao carregar carteiras:', erro);
    }
  }

  if (usuario?.id) {
    carregarCarteiras();
  }
}, [usuario?.id]);

useEffect(() => {
    async function carregarDados() {
      try {
        setCarregando(true);
        setErro('');

        const resposta = await transacaoService.buscarTodos();
        setTransacoes(resposta.data);

      } catch (erro) {
        console.error(erro);
        setErro('Não foi possível carregar os dados da dashboard.');
      } finally {
        setCarregando(false);
      }
    }

    carregarDados();
  }, []);

  useEffect(() => {
  async function carregarPagina() {
    try {
      setCarregandoTabela(true);

      const resposta = await transacaoService.buscarPaginado(
        lazyState.page,
        lazyState.rows,
        carteiraSelecionada
      );

      const pageData = resposta.data;

      setTransacoesPagina(pageData.content);
      setTotalRegistros(pageData.totalElements);

    } catch (erro) {
      console.error(erro);
      setErro('Não foi possível carregar os lançamentos.');
    } finally {
      setCarregandoTabela(false);
    }
  }

  carregarPagina();
}, [lazyState, carteiraSelecionada]);


useEffect(() => {
  let ativo = true;

  const desconectar = conectarEventos(async (evento, dados) => {
    if (evento !== 'carteira-atualizada') return;
    console.log('EVENTO RECEBIDO:', dados);

    try {
      const [resDados, resPagina] = await Promise.all([
        transacaoService.buscarTodos(),
        transacaoService.buscarPaginado(
          lazyState.page,
          lazyState.rows,
          carteiraSelecionada
        )
      ]);

      if (!ativo) return;

      setTransacoes(resDados.data);
      setTransacoesPagina(resPagina.data.content);
      setTotalRegistros(resPagina.data.totalElements);
      setErro('');

      console.log('Dashboard atualizada automaticamente!');

    } catch (erro) {
      if (ativo) {
        console.error('Erro ao atualizar Dashboard:', erro);
      }
    }
  });

  return () => {
    ativo = false;
    desconectar();
  };
}, [lazyState.page, lazyState.rows, carteiraSelecionada]);



  function onPageChange(event) {
    setLazyState({
      first: event.first,
      rows: event.rows,
      page: event.page
    });
  }

  async function limparFiltros() {
    setFiltroTipo('');
    setDataInicio('');
    setDataFim('');

    try {
      setCarregando(true);

      const resposta = await transacaoService.buscarTodos();

      setTransacoes(resposta.data || resposta);

    } catch (erro) {
      console.error(erro);
    } 
    finally {
      setCarregando(false);
    }
  }

  async function buscarPorTipo(tipo) {
    setFiltroTipo(tipo);
    
    if (!tipo) return limparFiltros();

    try {
      setCarregando(true);

      const resposta = await transacaoService.buscarPorTipo(tipo);

      setTransacoes(resposta.data || resposta);

    } catch (e) { console.error(e); }
    
    finally { setCarregando(false); }
  }

  async function buscarPorPeriodo() {

    if (!dataInicio || !dataFim) return;

    try {
      setCarregando(true);

      const resposta = await transacaoService.buscarPorPeriodo(dataInicio, dataFim);

      setTransacoes(resposta.data || resposta);

    } catch (e) { console.error(e); }

     finally { setCarregando(false); }
  }

  async function analisarFinancas() {
    setErroIA('');
    setCarregandoIA(true);
    try {
      const resposta = await analiseFinanceiraService.analisar({
        carteiraId: carteiraSelecionada || null,
        dataInicio: periodoIA.dataInicio,
        dataFim: periodoIA.dataFim
      });
      setAnaliseIA(resposta.data);
    } catch (erro) {
      console.error('Erro ao gerar análise financeira:', erro);
      setErroIA(erro.response?.data?.message || erro.response?.data?.detail ||
        'Não foi possível gerar a análise financeira. Tente novamente mais tarde.');
    } finally {
      setCarregandoIA(false);
    }
  }

const transacoesFiltradas = carteiraSelecionada? transacoes.filter((transacao) =>
   transacao.carteira?.id === carteiraSelecionada): transacoes;

const {totalReceitas,totalDespesas,saldo,resultado,percentual,percentualGrafico,dadosGrafico} = calcularResumo(transacoesFiltradas);
  
const descricaoTabela = (transacao) => (
  <div className="lancamento">
    <span className={transacao.tipo === 'RECEITA' ? 'tipo entrada' : 'tipo saida'}>
      <i className={transacao.tipo === 'RECEITA' ? 'pi pi-arrow-up' : 'pi pi-arrow-down'} />
    </span>

    <div className="lancamento-informacoes">
      <strong>{transacao.descricao || 'Sem descrição'}</strong>

      <small className="lancamento-usuario">
        <i className="pi pi-user"/> Registrado por {transacao.criadoPor?.nome || 'Usuário não identificado'}
      </small>
    </div>
  </div>
);


  async function excluirTransacao(id) {
    const confirmar = window.confirm('Tem certeza que deseja excluir esta transação?');
    if (confirmar) {
      try {
        setCarregandoTabela(true);
        setCarregando(true);
        
        await transacaoService.remover(id);
        
        const resDados = await transacaoService.buscarTodos();
        setTransacoes(resDados.data);

        const resTabela = await transacaoService.buscarPaginado(lazyState.page,lazyState.rows,carteiraSelecionada);
        setTransacoesPagina(resTabela.data.content);
        setTotalRegistros(resTabela.data.totalElements);

        console.error('Erro ao excluir:', erro);
        alert('Não foi possível excluir a transação.');
      } finally {
        setCarregandoTabela(false);
        setCarregando(false);
      }
    }
  }

  const acoesTabela = (transacao) => (
    <Button icon="pi pi-trash"  className="p-button-rounded p-button-danger p-button-text"  aria-label="Excluir"  onClick={() => excluirTransacao(transacao.id)}/>
  );

  const categoriaTabela = (transacao) => {
    return transacao.categoria?.nome || 'Sem categoria';
  };

  const dataTabela = (transacao) => {
    return formatarData(transacao.data);
  };

  const valorTabela = (transacao) => (
    <span className={transacao.tipo === 'RECEITA' ? 'valor-receita' : 'valor-despesa'}>
      {transacao.tipo === 'RECEITA' ? '+ ' : '- '}
      {formatarMoeda(transacao.valor)}
    </span>
  );

  return (
    <div className="pagina">

      <Sidebar />

      <main className="conteudo">
        <header className="cabecalho">
          <div>
            <p className="saudacao">VISÃO GERAL</p>
            <h1>Olá, {usuario?.nome || 'Usuário'}!</h1>
            <span>Confira como estão suas finanças neste mês.</span>
          </div>

          <div className="usuario">
            <Avatar label={usuario?.nome?.charAt(0).toUpperCase() || 'U'} shape="circle" className="avatar" />
            <div className="usuario-info">
              <strong>{usuario?.nome || 'Usuário'}</strong>
              <span>{usuario?.email || ''}</span>
            </div>
           <Button label="Meu perfil" icon="pi pi-user" text className="botao-alterar-senha" onClick={() => navigate('/perfil')}/>
          </div>
        </header>
        {erro && <div className="mensagem-erro">{erro}</div>}
        <div className="seletor-dashboard">
            <label htmlFor="carteira-dashboard">
                Visualizar carteira:
            </label>

              <select className="filtro-input" value={carteiraSelecionada}onChange={(e) => {

                const carteiraId = e.target.value;
                setCarteiraSelecionada(carteiraId);
                setAnaliseIA(null);
                setErroIA('');

                localStorage.setItem( `carteiraSelecionada_${usuario.id}`, carteiraId || 'todas');
                
                setLazyState((anterior) => ({...anterior,first: 0,page: 0}));}}aria-label="Selecionar carteira do gráfico">

                <option value="">Todas as carteiras</option>{carteiras.map((carteira) => (
                  <option key={carteira.id} value={carteira.id}>{carteira.nome}</option>))}
              </select>
        </div>
        <section className="resumo">
          <Card className="resumo-card saldo">
            <div className="card-topo">
              <span>Saldo atual</span>
              <div className="card-icone">
                <i className="pi pi-wallet" />
              </div>
            </div>
            <strong>
              {carregando ? 'Carregando...' : formatarMoeda(saldo)}
            </strong>
            <small>Valor disponível atualmente</small>
          </Card>

          <Card className="resumo-card receita">
            <div className="card-topo">
              <span>Receitas</span>
              <div className="card-icone">
                <i className="pi pi-arrow-up" />
              </div>
            </div>
            <strong>
              {carregando ? 'Carregando...' : formatarMoeda(totalReceitas)}
            </strong>
            <small>Total recebido no mês</small>
          </Card>

          <Card className="resumo-card despesa">
            <div className="card-topo">
              <span>Despesas</span>
              <div className="card-icone">
                <i className="pi pi-arrow-down" />
              </div>
            </div>
            <strong>
              {carregando ? 'Carregando...' : formatarMoeda(totalDespesas)}
            </strong>
            <small>Total gasto no mês</small>
          </Card>
        </section>

        <section className="paineis">
          <Card className="painel painel-grafico">
            <div className="painel-topo">
              <div>
                <h2>Receitas e despesas</h2>
                <p>Comparação financeira dos últimos seis meses.</p>
              </div>
             
            </div>
                        <div className="grafico">
              {!carregando && (
                <Chart type="bar" data={dadosGrafico} options={opcoesGrafico} style={{ width: '100%', height: '100%' }} />
              )}
            </div>
          </Card>

          <Card className="painel painel-resultado">
            <div className="painel-topo">
              <div>
                <h2>Resultado do período</h2>
                <p>Distribuição dos valores do mês.</p>
              </div>
            </div>
            <div className="resultado">
              <div className="resultado-circulo" style={{ '--percentual': `${percentualGrafico}%` }}>
                <strong>{percentual}%</strong>
                <span>comprometido</span>
              </div>

              <div className="resultado-valores">
                <div>
                  <span>Receitas</span>
                  <strong>{formatarMoeda(totalReceitas)}</strong>
                </div>
                <div>
                  <span>Despesas</span>
                  <strong>{formatarMoeda(totalDespesas)}</strong>
                </div>
                <div>
                  <span>Resultado</span>
                  <strong>{formatarMoeda(resultado)}</strong>
                </div>
              </div>
            </div>
          </Card>
        </section>

        <Card className="painel painel-ia">
          <div className="ia-topo">
            <div>
              <span className="ia-etiqueta"><i className="pi pi-sparkles" /> INTELIGÊNCIA ARTIFICIAL</span>
              <h2>Análise financeira com IA</h2>
              <p>Receba uma leitura dos dados agregados da carteira e do período selecionados.</p>
            </div>
            <Button label={carregandoIA ? 'Analisando...' : 'Analisar minhas finanças'}
              icon={carregandoIA ? 'pi pi-spin pi-spinner' : 'pi pi-sparkles'}
              onClick={analisarFinancas} disabled={carregandoIA} className="ia-botao" />
          </div>
          <div className="ia-filtros">
            <div className="filtro-grupo">
              <label className="filtro-label" htmlFor="ia-data-inicio">Data inicial</label>
              <input id="ia-data-inicio" type="date" className="filtro-input" value={periodoIA.dataInicio}
                max={periodoIA.dataFim} onChange={(e) => { setPeriodoIA((anterior) => ({ ...anterior, dataInicio: e.target.value })); setAnaliseIA(null); }} disabled={carregandoIA} />
            </div>
            <div className="filtro-grupo">
              <label className="filtro-label" htmlFor="ia-data-fim">Data final</label>
              <input id="ia-data-fim" type="date" className="filtro-input" value={periodoIA.dataFim}
                min={periodoIA.dataInicio} onChange={(e) => { setPeriodoIA((anterior) => ({ ...anterior, dataFim: e.target.value })); setAnaliseIA(null); }} disabled={carregandoIA} />
            </div>
            <div className="ia-carteira-atual">
              <span>Carteira analisada</span>
              <strong>{carteiras.find((carteira) => carteira.id === carteiraSelecionada)?.nome || 'Todas as carteiras'}</strong>
            </div>
          </div>
          {erroIA && <div className="mensagem-erro ia-erro">{erroIA}</div>}
          {analiseIA && <ResultadoAnalise texto={analiseIA.analise} />}
          <p className="ia-aviso"><i className="pi pi-info-circle" /> Sugestões geradas por inteligência artificial. Elas têm caráter informativo e não constituem aconselhamento financeiro profissional.</p>
        </Card>

        <section className="barra-filtros">
          <div className="filtro-grupo">
            <label className="filtro-label">Filtrar por Tipo</label>
            <select className="filtro-input" value={filtroTipo} onChange={(e) => buscarPorTipo(e.target.value)}>
              <option value="">Todas as transações</option>
              <option value="RECEITA">Apenas Receitas</option>
              <option value="DESPESA">Apenas Despesas</option>
            </select>
          </div>

          <div className="filtro-grupo">
            <label className="filtro-label">Data Início</label>
            <input type="date" className="filtro-input" value={dataInicio} onChange={(e) => setDataInicio(e.target.value)} />
          </div>

          <div className="filtro-grupo">
            <label className="filtro-label">Data Fim</label>
            <input type="date" className="filtro-input" value={dataFim} onChange={(e) => setDataFim(e.target.value)} />
          </div>

          <div className="filtro-botoes">
            <Button label="Buscar Período" icon="pi pi-search" onClick={buscarPorPeriodo} className="p-button-outlined filtro-botao" />
            <Button label="Limpar" icon="pi pi-times" onClick={limparFiltros} className="p-button-text p-button-danger filtro-botao" />
          </div>
        </section>

        <Card className="painel lista-transacoes">
          <div className="painel-topo">
            <div>
              <h2>Lançamentos recentes</h2>
              <p>Últimas movimentações registradas na sua conta.</p>
            </div>
            <Button label="Nova Transação" icon="pi pi-arrow-right" iconPos="right" text className="ver-todos" onClick={() => navigate('/transacoes')} />
          </div>
          <div className="tabela-container">
            <DataTable value={transacoesPagina} dataKey="id" loading={carregandoTabela} stripedRows
              emptyMessage="Nenhum lançamento encontrado." className="tabela" lazy
              paginator first={lazyState.first} rows={lazyState.rows} totalRecords={totalRegistros}
              onPage={onPageChange} rowsPerPageOptions={[5, 10, 20]}>
              <Column field="descricao" header="Descrição" body={descricaoTabela} />
              <Column field="categoria" header="Categoria" body={categoriaTabela} />
              <Column field="data" header="Data" body={dataTabela} />
              <Column field="valor" header="Valor" body={valorTabela} />
              <Column body={acoesTabela} style={{ width: '5rem', textAlign: 'center' }} />
            </DataTable>
          </div>
        </Card>
      </main>
    </div>
  );
}

export default Dashboard;
