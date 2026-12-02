
package com.ifpr.backend.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.backend.entity.Carteira;
import com.ifpr.backend.entity.CarteiraMembro;
import com.ifpr.backend.entity.Categoria;
import com.ifpr.backend.entity.Transacao;
import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.entity.enums.PapelCarteira;
import com.ifpr.backend.entity.enums.PerfilUsuario;
import com.ifpr.backend.entity.enums.TipoTransacao;
import com.ifpr.backend.repository.CarteiraMembroRepository;
import com.ifpr.backend.repository.CarteiraRepository;
import com.ifpr.backend.repository.CategoriaRepository;
import com.ifpr.backend.repository.TransacaoRepository;
import com.ifpr.backend.repository.UsuarioRepository;

@Service
public class TransacaoService {

  @Autowired
  private TransacaoRepository repository;

  @Autowired
  private CarteiraRepository carteiraRepository;

  @Autowired
  private CarteiraMembroRepository membroRepository;

  @Autowired
  private UsuarioRepository usuarioRepository;

  @Autowired
  private CategoriaRepository categoriaRepository;
    @Autowired
  private UsuarioService user;

  @Autowired
  private AutenticacaoService autenticacao;

  @Autowired
  private EventoTempoRealService eventoTempoRealService;

  private void verificarPermissao(UUID carteiraId, Long usuarioId, boolean editar) {
    if (!autenticacao.usuarioId().equals(usuarioId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
    }
    Usuario usuario = user.buscarPorId(usuarioId);
    Carteira carteira = carteiraRepository.findById(carteiraId)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carteira não encontrada."));

    if (carteira.getDono().getId() == usuarioId || usuario.getPerfil().equals(PerfilUsuario.ADMIN)) {
      return;
    }

    CarteiraMembro membro = membroRepository.findByCarteiraIdAndUsuarioId(carteiraId, usuarioId)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não participa desta carteira."));

    if (editar && membro.getPapel() != PapelCarteira.EDITOR) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para modificar esta carteira.");
    }
  }

  private Categoria verificarCategoria(Categoria categoria, Long usuarioId) {

    if (categoria == null) {
      return null;
    }

    Categoria categoriaBD = categoriaRepository.findById(categoria.getId())
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria não encontrada."));

    if (categoriaBD.getUsuario().getId() != usuarioId) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Esta categoria não pertence ao usuário.");
    }

    return categoriaBD;
  }

  @Transactional
  public Transacao inserir(Transacao transacao, Long usuarioId) {
    Usuario usuario = user.buscarPorId(usuarioId);
    
     if (transacao.getCarteira() == null || transacao.getCarteira().getId() == null) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe uma carteira.");
    }

    if (autenticacao.usuarioId().equals(usuarioId) || usuario.getPerfil().equals(PerfilUsuario.ADMIN )){

         UUID carteiraId = transacao.getCarteira().getId();

    verificarPermissao(carteiraId, usuarioId, true);

    Carteira carteira = carteiraRepository.findById(carteiraId)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carteira não encontrada."));   

    transacao.setId(null);
    transacao.setCarteira(carteira);
    transacao.setCriadoPor(usuario);
    transacao.setCategoria(verificarCategoria(transacao.getCategoria(), usuarioId));

    Transacao transacaoSalva = repository.save(transacao);

    eventoTempoRealService.notificarCarteira(carteiraId);

    return transacaoSalva;

       
    }
    else {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
    }
  

   
  }

  public List<Transacao> listarTodos(Long usuarioId) {

    Usuario usuario = user.buscarPorId(autenticacao.usuarioId());
    
    if (usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
      return repository.findAll();
    }

    if (usuario.getId() == usuarioId){
          return repository.buscarTransacoesDoUsuario(usuarioId);
    }
    
    else {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "aceso negado");
    }
  }

  public Transacao buscarPorId(Long id, Long usuarioId) {

    Transacao transacao = repository.findById(id)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transação não encontrada."));

    verificarPermissao(transacao.getCarteira().getId(), usuarioId, false);

    return transacao;
  }

  @Transactional
  public void remover(Long id, Long usuarioId) {


    Transacao transacao = buscarPorId(id, usuarioId);

    UUID carteiraId = transacao.getCarteira().getId();

    verificarPermissao(carteiraId, usuarioId, true);

    repository.delete(transacao);

    eventoTempoRealService.notificarCarteira(carteiraId);
  }

  @Transactional
  public Transacao alterar(Transacao transacao, Long usuarioId) {

    if (transacao.getId() == null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a transação.");
    }

    Transacao transacaoBD = buscarPorId(transacao.getId(), usuarioId);

    UUID carteiraId = transacaoBD.getCarteira().getId();

    verificarPermissao(carteiraId, usuarioId, true);

    transacaoBD.setCategoria(verificarCategoria(transacao.getCategoria(), usuarioId));
    transacaoBD.setTipo(transacao.getTipo());
    transacaoBD.setValor(transacao.getValor());
    transacaoBD.setDescricao(transacao.getDescricao());
    transacaoBD.setData(transacao.getData());

    Transacao transacaoSalva = repository.save(transacaoBD);

    eventoTempoRealService.notificarCarteira(carteiraId);

    return transacaoSalva;
  }

  public List<Transacao> buscarPorTipo(Long usuarioId, TipoTransacao tipo) {
  
    Usuario usuario = user.buscarPorId(usuarioId);
    if (usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
      return repository.findByTipo(tipo);
    }
    return repository.buscarPorTipo(usuarioId, tipo);
  }

  public List<Transacao> buscarPorCategoria(Long usuarioId, Long categoriaId) {
    Usuario usuario = user.buscarPorId(usuarioId);
    if(usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
      return repository.findByCategoriaId(categoriaId);
    }
    return repository.buscarPorCategoria(usuarioId, categoriaId);
  }

  public List<Transacao> buscarPorPeriodo(Long usuarioId, LocalDate dataInicio, LocalDate dataFim) {
    Usuario usuario = user.buscarPorId(usuarioId);
    if (usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
      return repository.findByDataBetween(dataInicio, dataFim);
    }
    return repository.buscarPorPeriodo(usuarioId, dataInicio, dataFim);
  }

  public Page<Transacao> buscarPaginado(Long usuarioId, UUID carteiraId, Pageable pageable) {
    Usuario usuario = user.buscarPorId(usuarioId);

    if (usuario.getPerfil().equals(PerfilUsuario.ADMIN) && carteiraId != null ){
      return repository.findByCarteiraId(carteiraId, pageable);
    }
    if (usuario.getPerfil().equals(PerfilUsuario.ADMIN) && carteiraId == null){
      return repository.findAll(pageable);
    }
    if (carteiraId != null) {
      verificarPermissao(carteiraId, usuarioId, false);
      return repository.buscarPaginadoPorCarteira(usuarioId, carteiraId, pageable);
    }

    return repository.buscarPaginadoDoUsuario(usuarioId, pageable);
  }

  public List<Transacao> buscarParaRelatorio(Long usuarioId, UUID carteiraId, TipoTransacao tipo,
      Long categoriaId, LocalDate dataInicio, LocalDate dataFim) {
    Usuario usuario = user.buscarPorId(usuarioId);

    if ((dataInicio == null) != (dataFim == null)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe as datas inicial e final do período.");
    }
    if (dataInicio != null && dataInicio.isAfter(dataFim)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A data inicial não pode ser posterior à data final.");
    }
    if (carteiraId != null) {
      verificarPermissao(carteiraId, usuarioId, false);
    }
    if (categoriaId != null && !categoriaRepository.existsById(categoriaId)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoria inválida.");
    }

    boolean administrador = usuario.getPerfil().equals(PerfilUsuario.ADMIN);
    return repository.buscarParaRelatorio(usuarioId, administrador, carteiraId, tipo, categoriaId,
      dataInicio, dataFim);
  }

  public List<Transacao> buscarDasCarteirasDoUsuarioAte(Long usuarioId, LocalDate fim) {
    return repository.buscarParaRelatorio(usuarioId, false, null, null, null, null, fim);
  }

  public String buscarNomeCarteiraParaRelatorio(UUID carteiraId, Long usuarioId) {
    verificarPermissao(carteiraId, usuarioId, false);
    return carteiraRepository.findById(carteiraId)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carteira não encontrada."))
      .getNome();
  }

  public String buscarNomeCategoriaParaRelatorio(Long categoriaId) {
    return categoriaRepository.findById(categoriaId)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoria inválida."))
      .getNome();
  }
}
