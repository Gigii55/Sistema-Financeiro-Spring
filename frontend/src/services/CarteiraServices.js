import BaseService from './BaseServices';

class CarteiraServices extends BaseService {

  constructor() {
    super('/carteiras');
  }

  async remover(id) {
    return this.api.delete(`/carteiras/${id}`);
  }
}

export default CarteiraServices;
