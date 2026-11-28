package com.ifpr.backend.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import com.ifpr.backend.service.AutenticacaoService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.ifpr.backend.dto.AlterarSenhaDTO;
import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.service.UsuarioService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioService service;

    @Autowired
    private AutenticacaoService autenticacao;

        @PostMapping
        public ResponseEntity<?> inserir(@Valid @RequestBody Usuario usuario) {
            if (service.emailJaCadastrado(usuario.getEmail())) {
                 return ResponseEntity.badRequest().body("Este e-mail já está cadastrado.");
    }
     return ResponseEntity.ok(service.inserir(usuario));
}

    @PutMapping
    public Usuario alterar(@Valid @RequestBody Usuario usuario) {
        return service.alterar(usuario);
    }

    @GetMapping
    public List<Usuario> listarTodos() {
        return service.listarTodos();
    }

    @GetMapping("/{id}")
    public Usuario buscarPorId(@PathVariable("id") Long id) {
        return service.buscarPorId(id);
    }

    @DeleteMapping("/{id}")
    public void remover(@PathVariable("id") Long id) {
        service.remover(id);
    }
    
    
// O cabeçalho exige preflight CORS em chamadas de outra origem e protege as rotas com cookie.
@PostMapping(value = "/login", headers = "X-Auth-Request=1")
public ResponseEntity<?> login(@RequestBody Usuario dados,
        @CookieValue(name = AutenticacaoService.REFRESH_COOKIE, required = false) String anterior) {
    Usuario usuario = service.login(dados.getEmail(), dados.getSenha());
    if (usuario == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("E-mail ou senha inválidos.");
    }

    autenticacao.revogar(anterior);
    String refresh = autenticacao.iniciar(usuario);
    return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .header(HttpHeaders.SET_COOKIE, autenticacao.cookie(refresh).toString())
            .body(autenticacao.renovar(refresh));
}

@PostMapping(value = "/refresh", headers = "X-Auth-Request=1")
public ResponseEntity<AutenticacaoService.RespostaAutenticacao> refresh(
        @CookieValue(name = AutenticacaoService.REFRESH_COOKIE, required = false) String refresh) {
    return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(autenticacao.renovar(refresh));
}

@PostMapping(value = "/logout", headers = "X-Auth-Request=1")
public ResponseEntity<Void> logout(
        @CookieValue(name = AutenticacaoService.REFRESH_COOKIE, required = false) String refresh) {
    autenticacao.revogar(refresh);
    return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, autenticacao.cookie(null).toString())
            .build();
}

@PutMapping("/senha")
public ResponseEntity<?> alterarSenha(@RequestBody AlterarSenhaDTO dados) {

    boolean alterou = service.alterarSenha( dados.getEmail(),dados.getSenhaAtual(),dados.getNovaSenha());

    if (!alterou) {
        return ResponseEntity.badRequest().body("E-mail ou senha atual incorretos.");
    }

    return ResponseEntity.ok("Senha alterada com sucesso.");
}

@PutMapping("/{id}/nome")
public Usuario alterarNome(@PathVariable Long id,@RequestBody @Valid AlterarNomeDTO dados) {
    return service.alterarNome(id, dados.nome());
}

public record AlterarNomeDTO(@NotBlank@Size(max = 100)String nome) {}
}
