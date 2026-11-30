package com.ifpr.backend.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.backend.entity.Categoria;
import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.entity.enums.PerfilUsuario;
import com.ifpr.backend.repository.CategoriaRepository;

@Service
public class CategoriaService {

    @Autowired
    private CategoriaRepository repository;
    @Autowired
    private AutenticacaoService autenticacao;
    @Autowired
    private UsuarioService user;

    public Categoria inserir(Categoria categoria) {
        Usuario usuario = user.buscarPorId(autenticacao.usuarioId());
        categoria.setId(0);
        categoria.setUsuario(usuario);
        return repository.save(categoria);
    }

    public List<Categoria> listarTodos(Long usuarioId) {
        Usuario usuario = user.buscarPorId(autenticacao.usuarioId());

        if (usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
            return repository.findAll();
        }

        if (usuario.getId() != usuarioId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado.");
        }
        return repository.findByUsuarioId(usuario.getId());
    }

    public Categoria buscarPorId(Long id) {

        Usuario usuario = user.buscarPorId(autenticacao.usuarioId());
        Categoria categoria =  repository.findById(id).orElseThrow(() -> new ResponseStatusException
        (HttpStatus.NOT_FOUND, "Categoria não encontrada"));

        if (usuario.getPerfil().equals(PerfilUsuario.ADMIN)|| categoria.getUsuario().getId() == usuario.getId()){
            return categoria;
        }
        else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
        }
    }

    public void remover(Long id) {
        Usuario usuario = user.buscarPorId (autenticacao.usuarioId());
        Categoria categoria = buscarPorId(id);
        if (categoria.getUsuario().getId() == usuario.getId() || usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
            repository.delete(categoria);
        }
        else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
        }
    }

    public Categoria alterar(Categoria categoria) {
        
        Categoria categoriaBD = buscarPorId(categoria.getId());
        Usuario usuario = user.buscarPorId(autenticacao.usuarioId());

        if (categoriaBD.getUsuario().getId() == usuario.getId() || usuario.getPerfil().equals(PerfilUsuario.ADMIN)){
            
        categoriaBD.setNome(categoria.getNome());
        categoriaBD.setTipo(categoria.getTipo());
        categoriaBD.setCor(categoria.getCor());
        categoriaBD.setIcone(categoria.getIcone());

        return repository.save(categoriaBD);
        }
        else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
        }
    }
}
