
package com.ifpr.backend.service;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.backend.entity.Carteira;
import com.ifpr.backend.entity.CarteiraMembro;
import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.entity.enums.PapelCarteira;
import com.ifpr.backend.entity.enums.PerfilUsuario;
import com.ifpr.backend.repository.CarteiraMembroRepository;
import com.ifpr.backend.repository.CarteiraRepository;
import com.ifpr.backend.repository.UsuarioRepository;

@Service
public class CarteiraService {

  @Autowired
  private CarteiraRepository repository;

  @Autowired
  private CarteiraMembroRepository membroRepository;

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Autowired
  private AutenticacaoService autenticacao;


  @Transactional
  public Carteira inserir(Carteira carteira, Long usuarioId) {
    buscarUsuarioAutenticado(usuarioId);
    return criarComDono(carteira, usuarioId);
  }

  Carteira criarComDono(Carteira carteira, Long usuarioId) {

      Usuario dono = usuarioRepository.findById(usuarioId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));

          carteira.setId(null);
          carteira.setDono(dono);
          Carteira carteiraSalva = repository.save(carteira);
          CarteiraMembro membro = new CarteiraMembro();
          membro.setCarteira(carteiraSalva);
          membro.setUsuario(dono);
          membro.setPapel(PapelCarteira.DONO);
          membroRepository.save(membro);

          return carteiraSalva;
   
  }


  private Usuario buscarUsuarioAutenticado(Long usuarioId) {
    if (!autenticacao.usuarioId().equals(usuarioId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }
    return usuarioRepository.findById(usuarioId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado."));
  }

  public List<Carteira> listarTodos(Long usuarioId) {
    Usuario usuario = buscarUsuarioAutenticado(usuarioId);

    if(usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
      return repository.findAll();
    }
    else if (usuario.getId()==usuarioId){
      return repository.buscarCarteirasDoUsuario(usuarioId);
    }
    else{
       throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
    }
  }

  private Carteira buscarPorId(UUID id) {
    return repository.findById(id)
.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carteira não encontrada."));
  }

  public Carteira buscarPorId(UUID id, Long usuarioId) {

    Carteira carteira = buscarPorId(id);
    Usuario usuario = buscarUsuarioAutenticado(usuarioId);

    boolean participa = membroRepository.findByCarteiraIdAndUsuarioId(id,usuarioId).isPresent();

    if (usuario.getPerfil().equals(PerfilUsuario.ADMIN) || carteira.getDono().getId() == usuarioId || participa) {
      return carteira;
    }
    else {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
    }

  }

  public void remover(UUID id, Long usuarioId) {

    Usuario usuario = buscarUsuarioAutenticado(usuarioId);

    Carteira carteira = buscarPorId(id);

    if (usuario.getPerfil().equals(PerfilUsuario.ADMIN)|| carteira.getDono().getId() == usuarioId){
        repository.delete(carteira);
    }
    else {
    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
   }

  
  }

  public Carteira alterar(Carteira carteira, Long usuarioId) {

    Carteira carteiraBD = buscarPorId(carteira.getId());
    Usuario usuario = buscarUsuarioAutenticado(usuarioId);

    if (carteiraBD.getDono().getId() == usuarioId || usuario.getPerfil().equals(PerfilUsuario.ADMIN)) {
        carteiraBD.setNome(carteira.getNome());
        carteiraBD.setDescricao(carteira.getDescricao());
        return repository.save(carteiraBD);
    }

   else {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Apenas o dono pode alterar a carteira.");
    }

   
  }
}
