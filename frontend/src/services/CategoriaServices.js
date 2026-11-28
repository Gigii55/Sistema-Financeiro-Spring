import BaseService from './BaseServices';
import { obterSessao } from './authSession';

class CategoriaServices extends BaseService {
  constructor() {
    super('/categorias');
  }

  async buscarTodos() {
    const { usuario } = obterSessao();

    return this.api.get('/categorias', {params: {usuarioId: usuario?.id}});
  }

  async remover(id) {
    return this.api.delete(`/categorias/${id}`);
  }
}

export default CategoriaServices;
