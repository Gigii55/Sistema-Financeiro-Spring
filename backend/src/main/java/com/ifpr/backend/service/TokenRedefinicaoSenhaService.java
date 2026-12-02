package com.ifpr.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import com.ifpr.backend.entity.TokenRedefinicaoSenha;
import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.repository.TokenRedefinicaoSenhaRepository;
import com.ifpr.backend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TokenRedefinicaoSenhaService {

    private static final int TAMANHO_RESUMO = 36;
    private static final Duration VALIDADE = Duration.ofHours(1);
    private static final Duration INTERVALO_MINIMO = Duration.ofMinutes(1);
    private final SecureRandom random = new SecureRandom();
    private final TokenRedefinicaoSenhaRepository repository;
    private final UsuarioRepository usuarios;

    public TokenRedefinicaoSenhaService(TokenRedefinicaoSenhaRepository repository, UsuarioRepository usuarios) {
        this.repository = repository;
        this.usuarios = usuarios;
    }

    @Transactional
    Optional<LinkRecuperacao> gerarToken(String email) {
        Usuario usuario = usuarios.buscarParaAutenticacao(email).orElse(null);
        LocalDateTime agora = LocalDateTime.now();
        if (usuario == null || repository.existsByUsuarioIdAndExpiraEmAfter(
                usuario.getId(), agora.plus(VALIDADE).minus(INTERVALO_MINIMO))) {
            return Optional.empty();
        }

        repository.invalidarPendentes(usuario.getId());
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        TokenRedefinicaoSenha token = new TokenRedefinicaoSenha();
        token.setUsuario(usuario);
        token.setToken(resumir(codigo).substring(0, TAMANHO_RESUMO));
        token.setExpiraEm(agora.plus(VALIDADE));
        repository.save(token);
        return Optional.of(new LinkRecuperacao(usuario.getEmail(), codigo));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    Usuario consumir(String codigo) {
        if (codigo == null || !codigo.matches("[A-Za-z0-9_-]{43}")) {
            throw tokenInvalido();
        }

        String resumoCompleto = resumir(codigo);
        String resumo = resumoCompleto.substring(0, TAMANHO_RESUMO);
        Long usuarioId = repository.buscarUsuarioId(resumo).orElse(null);
        if (usuarioId == null) {
            resumo = resumoCompleto;
            usuarioId = repository.buscarUsuarioId(resumo).orElseThrow(this::tokenInvalido);
        }
        // Emissão, consumo e alterações de senha bloqueiam primeiro a linha do usuário.
        Usuario usuario = usuarios.buscarPorIdParaAtualizacao(usuarioId).orElseThrow(this::tokenInvalido);
        TokenRedefinicaoSenha token = repository.findByToken(resumo).orElseThrow(this::tokenInvalido);
        if (token.isUtilizado() || !token.getExpiraEm().isAfter(LocalDateTime.now())) {
            throw tokenInvalido();
        }

        repository.invalidarPendentes(usuarioId);
        return usuario;
    }

    private ResponseStatusException tokenInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token de redefinição inválido ou expirado.");
    }

    private String resumir(String codigo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(codigo.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível.", erro);
        }
    }

    record LinkRecuperacao(String email, String codigo) {
        @Override
        public String toString() {
            return "LinkRecuperacao[credencial protegida]";
        }
    }
}
