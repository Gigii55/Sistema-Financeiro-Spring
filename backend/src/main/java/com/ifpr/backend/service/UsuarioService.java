package com.ifpr.backend.service;

import java.util.List;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ifpr.backend.entity.Carteira;
import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.entity.enums.PerfilUsuario;
import com.ifpr.backend.repository.TokenRedefinicaoSenhaRepository;
import com.ifpr.backend.repository.UsuarioRepository;

@Service
public class UsuarioService {

    @Autowired
    private UsuarioRepository repository;

    @Autowired
    private CarteiraService carteiraService; 

    @Autowired 
    private AutenticacaoService autenticacao;

    @Autowired
    private TokenRedefinicaoSenhaRepository tokensRedefinicao;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Transactional
    public Usuario inserir(Usuario usuario) {

        usuario.setSenha(codificarSenha(credencialDeCadastro(usuario)));
        usuario.setPerfil(PerfilUsuario.USUARIO);
        usuario.setId(0);

        Usuario usuarioSalvo = repository.save(usuario);

        Carteira carteira = new Carteira();
        carteira.setNome("Minha Carteira");
        carteira.setDescricao("Carteira padrão criada automaticamente no cadastro");
        carteiraService.criarComDono(carteira, usuarioSalvo.getId());
        return usuarioSalvo;
    }

    public List<Usuario> listarTodos() {
        Usuario user = buscarPorId(autenticacao.usuarioId());
        if (user.getPerfil() == PerfilUsuario.ADMIN) {
        List<Usuario> lista = repository.findAll();
            return lista;
        }   
        else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
        }   
    }

    public Usuario buscarPorId(Long id) {
        Usuario user = repository.findById(autenticacao.usuarioId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado"));
            if (user.getPerfil() == PerfilUsuario.ADMIN || user.getId() == id) {
                return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));}
            else {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
            }
    }

    public void remover(Long id) {
        Usuario usuario = buscarPorId(id);
        repository.delete(usuario);
        }   
    

    @Transactional
    public Usuario alterar(Usuario usuario) {
        
        buscarPorId(usuario.getId());
        Usuario usuarioBD = repository.buscarPorIdParaAtualizacao(usuario.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        usuarioBD.setNome(usuario.getNome());
        usuarioBD.setEmail(usuario.getEmail());
        usuarioBD.setSenha(codificarSenha(credencialDeCadastro(usuario)));

        tokensRedefinicao.invalidarPendentes(usuarioBD.getId());
        return repository.save(usuarioBD);
    }

    public boolean emailJaCadastrado(String email) {
        return repository.existsByEmail(email);
    }

    @Transactional
    public Usuario login(String email, String senha) {

        Usuario usuario = repository.buscarParaAutenticacao(email).orElse(null);

        if (usuario == null) {
            return null;
        }

        if (!senhaCorreta(senha, usuario.getSenha())) {
            return null;
        }

        if (usuario.getSenha().length() != 60) {
            usuario.setSenha(codificarSenha(senha));
        }
        return usuario;
    }

    @Transactional
    public boolean alterarSenha(String email, String senhaAtual, String novaSenha) {

        Usuario user = buscarPorId(autenticacao.usuarioId());

        Usuario usuario = repository.buscarParaAutenticacao(email).orElse(null);

        if (usuario == null) {
            return false;
        }

        if (user.getId() == usuario.getId() || user.getPerfil() == PerfilUsuario.ADMIN){

        
        if (!senhaCorreta(senhaAtual, usuario.getSenha())) {
            return false;
        }

        usuario.setSenha(codificarNovaSenha(novaSenha));
        repository.save(usuario);
        tokensRedefinicao.invalidarPendentes(usuario.getId());

        return true;
    }
    else{
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "acesso negado");
    }
    }

    private String credencialDeCadastro(Usuario usuario) {
        String senha = usuario.getSenha();
        if (senha == null || senha.length() < 6 || senha.length() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A senha deve ter entre 6 e 20 caracteres.");
        }
        return senha;
    }

    public String codificarSenha(String senha) {
        if (senha == null || senha.getBytes(StandardCharsets.UTF_8).length > 72 ||
                senha.indexOf(0) >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha incompatível com BCrypt.");
        }
        return passwordEncoder.encode(senha);
    }

    String codificarNovaSenha(String senha) {
        if (senha == null || senha.isBlank() || senha.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A nova senha deve ter pelo menos 6 caracteres.");
        }
        return codificarSenha(senha);
    }

    private boolean senhaCorreta(String informada, String armazenada) {
        if (informada == null || informada.indexOf(0) >= 0) {
            return false;
        }
        byte[] entrada = informada.getBytes(StandardCharsets.UTF_8);
        if (entrada.length > 72) {
            return false;
        }
        if (armazenada.length() == 60 && armazenada.startsWith("$2")) {
            return passwordEncoder.matches(informada, armazenada);
        }
        // A coluna antiga armazenava até 20 caracteres em texto puro.
        return armazenada.codePointCount(0, armazenada.length()) <= 20
                && MessageDigest.isEqual(armazenada.getBytes(StandardCharsets.UTF_8), entrada);
    }

    public Usuario alterarNome(Long id, String nome) {

    if (nome == null || nome.isBlank() || nome.trim().length() > 100) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome inválido.");
    }

    Usuario usuario = buscarPorId(id);
    usuario.setNome(nome.trim());

    return repository.save(usuario);
}
}
