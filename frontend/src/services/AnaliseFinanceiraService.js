import api from '../configs/axiosConfig';

class AnaliseFinanceiraService {
  async analisar(dados) {
    return api.post('/analise-financeira', dados);
  }
}

export default AnaliseFinanceiraService;
