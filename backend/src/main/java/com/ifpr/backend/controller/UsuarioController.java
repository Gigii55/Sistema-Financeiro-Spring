package com.ifpr.backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;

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

@Tag(name = "Usuários")
@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioService service;

    @Autowired
    private AutenticacaoService autenticacao;

        @Operation(summary = "Cadastrar usuário")
        @ApiResponse(responseCode = "200", description = "Conta cadastrada",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = Usuario.class)))
        @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
        @PostMapping
        public ResponseEntity<?> inserir(@Valid @RequestBody Usuario usuario) {
            if (service.emailJaCadastrado(usuario.getEmail())) {
                 return ResponseEntity.badRequest().body("Este e-mail já está cadastrado.");
    }
     return ResponseEntity.ok(service.inserir(usuario));
}

    @Operation(summary = "Atualizar usuário", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
    @PutMapping
    public Usuario alterar(@Valid @RequestBody Usuario usuario) {
        return service.alterar(usuario);
    }

    @Operation(summary = "Listar usuários como administrador", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @GetMapping
    public List<Usuario> listarTodos() {
        return service.listarTodos();
    }

    @Operation(summary = "Consultar usuário por ID", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
    @GetMapping("/{id}")
    public Usuario buscarPorId(@PathVariable("id") Long id) {
        return service.buscarPorId(id);
    }

    @Operation(summary = "Remover usuário", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
    @ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
    @DeleteMapping("/{id}")
    public void remover(@PathVariable("id") Long id) {
        service.remover(id);
    }
    
    @Operation(summary = "Entrar e emitir JWT e cookie de refresh",
            tags = "Autenticação", parameters = @Parameter(name = "X-Auth-Request", in = ParameterIn.HEADER,
                    required = true, schema = @Schema(allowableValues = "1", defaultValue = "1")))
    @ApiResponse(responseCode = "200", description = "JWT emitido com cookie HttpOnly",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = AutenticacaoService.RespostaAutenticacao.class)))
    @ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
    @ApiResponse(responseCode = "429", description = "Limite de requisições atingido", content = @Content)
    @PostMapping(value = "/login", headers = "X-Auth-Request=1")
public ResponseEntity<?> login(@RequestBody LoginDTO dados,
        @CookieValue(name = AutenticacaoService.REFRESH_COOKIE, required = false) String anterior) {
    Usuario usuario = dados.email() == null || dados.email().length() > 150
            ? null : service.login(dados.email(), dados.senha());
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

@Operation(summary = "Renovar JWT com o cookie de refresh",
        tags = "Autenticação", parameters = @Parameter(name = "X-Auth-Request", in = ParameterIn.HEADER,
                required = true, schema = @Schema(allowableValues = "1", defaultValue = "1")))
@ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
@ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
@PostMapping(value = "/refresh", headers = "X-Auth-Request=1")
public ResponseEntity<AutenticacaoService.RespostaAutenticacao> refresh(
        @CookieValue(name = AutenticacaoService.REFRESH_COOKIE, required = false) String refresh) {
    return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(autenticacao.renovar(refresh));
}

@Operation(summary = "Encerrar sessão e apagar o cookie",
        tags = "Autenticação", parameters = @Parameter(name = "X-Auth-Request", in = ParameterIn.HEADER,
                required = true, schema = @Schema(allowableValues = "1", defaultValue = "1")))
@ApiResponse(responseCode = "204", description = "Operação concluída, sem corpo", content = @Content)
@PostMapping(value = "/logout", headers = "X-Auth-Request=1")
public ResponseEntity<Void> logout(
        @CookieValue(name = AutenticacaoService.REFRESH_COOKIE, required = false) String refresh) {
    autenticacao.revogar(refresh);
    return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, autenticacao.cookie(null).toString())
            .build();
}

@Operation(summary = "Alterar senha com a senha atual", security = @SecurityRequirement(name = "bearerAuth"))
@ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
@ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
@ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
@ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
@PutMapping("/senha")
public ResponseEntity<?> alterarSenha(@RequestBody AlterarSenhaDTO dados) {

    boolean alterou = service.alterarSenha( dados.getEmail(),dados.getSenhaAtual(),dados.getNovaSenha());

    if (!alterou) {
        return ResponseEntity.badRequest().body("E-mail ou senha atual incorretos.");
    }

    return ResponseEntity.ok("Senha alterada com sucesso.");
}

@Operation(summary = "Atualizar nome de usuário", security = @SecurityRequirement(name = "bearerAuth"))
@ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
@ApiResponse(responseCode = "401", description = "Credencial ausente ou inválida", content = @Content)
@ApiResponse(responseCode = "400", description = "Requisição inválida", content = @Content)
@ApiResponse(responseCode = "403", description = "Acesso negado", content = @Content)
@ApiResponse(responseCode = "404", description = "Recurso não encontrado", content = @Content)
@PutMapping("/{id}/nome")
public Usuario alterarNome(@PathVariable Long id,@RequestBody @Valid AlterarNomeDTO dados) {
    return service.alterarNome(id, dados.nome());
}

public record LoginDTO(String email, @Schema(accessMode = Schema.AccessMode.WRITE_ONLY) String senha) {}

public record AlterarNomeDTO(@NotBlank@Size(max = 100)String nome) {}
}
