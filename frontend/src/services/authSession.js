let sessao = { usuario: null, accessToken: null, pronta: false };
const assinantes = new Set();

export function obterSessao() {
  return sessao;
}

export function observarSessao(assinante) {
  assinantes.add(assinante);
  return () => assinantes.delete(assinante);
}

export function definirSessao(dados) {
  sessao = {
    usuario: dados?.usuario ?? null,
    accessToken: dados?.accessToken ?? null,
    pronta: true
  };
  assinantes.forEach(assinante => assinante());
}

export function atualizarUsuario(usuario) {
  if (sessao.usuario?.id === usuario.id) {
    definirSessao({ ...sessao, usuario });
  }
}
