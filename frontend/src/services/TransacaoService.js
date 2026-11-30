import api from '../configs/axiosConfig';

class TransacaoService {

    async buscarTodos() {
        return api.get('/transacoes');
    }

    async buscarPaginado(pagina, tamanho = 4, carteiraId = '') {
        return api.get('/transacoes/paginado', {
            params: {
                carteiraId: carteiraId || undefined,
                page: pagina,
                size: tamanho,
                sort: 'data,desc'
            }
        });
    }

    async buscarPorTipo(tipo) {
        return api.get('/transacoes/filtro', {
            params: {
                tipo
            }
        });
    }

    async buscarPorCategoria(categoriaId) {
        return api.get('/transacoes/filtro-categoria', {
            params: {
                categoriaId
            }
        });
    }

    async buscarPorPeriodo(dataInicio, dataFim) {
        return api.get('/transacoes/filtro-periodo', {
            params: {
                dataInicio,
                dataFim
            }
        });
    }

    async inserir(payload) {
        return api.post('/transacoes', payload);
    }

    async remover(id) {
        return api.delete(`/transacoes/${id}`);
    }

    async exportarRelatorio(filtros) {
        return api.get('/transacoes/relatorio', {
            params: filtros,
            responseType: 'blob'
        });
    }
}

export default TransacaoService;
