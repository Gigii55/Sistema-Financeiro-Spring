package com.ifpr.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.repository.UsuarioRepository;
import com.ifpr.backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AutenticacaoService {

    public static final String REFRESH_COOKIE = "refresh_token";

    private final Map<String, Credencial> credenciais = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final UsuarioRepository usuarios;
    private final JwtService jwt;
    private final Duration validadeRefresh;
    private final boolean cookieSecure;
    private final String cookieSameSite;

    public AutenticacaoService(UsuarioRepository usuarios, JwtService jwt,
            @Value("${app.auth.refresh-expiration}") Duration validadeRefresh,
            @Value("${app.auth.cookie-secure}") boolean cookieSecure,
            @Value("${app.auth.cookie-same-site}") String cookieSameSite) {
        if (validadeRefresh.toSeconds() < 1 || ("None".equalsIgnoreCase(cookieSameSite) && !cookieSecure)) {
            throw new IllegalArgumentException("Configure uma validade positiva e use Secure com SameSite=None.");
        }
        this.usuarios = usuarios;
        this.jwt = jwt;
        this.validadeRefresh = validadeRefresh;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
    }

    public String iniciar(Usuario usuario) {
        Instant agora = Instant.now();
        credenciais.values().removeIf(credencial -> !credencial.expiraEm().isAfter(agora));
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        credenciais.put(resumo(refresh), new Credencial(usuario.getId(), usuario.getSenha(), agora.plus(validadeRefresh)));
        return refresh;
    }

    public RespostaAutenticacao renovar(String refresh) {
        String chave = refresh == null ? null : resumo(refresh);
        Usuario usuario = usuarioDaCredencial(chave);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido ou expirado.");
        }
        return new RespostaAutenticacao(jwt.gerar(usuario.getId(), chave), usuario);
    }

    public Long validarAcesso(String token) {
        JwtService.Acesso acesso = jwt.validar(token);
        if (acesso == null) {
            return null;
        }
        Usuario usuario = usuarioDaCredencial(acesso.credencial());
        return usuario != null && usuario.getId() == acesso.usuarioId() ? usuario.getId() : null;
    }

    public void revogar(String refresh) {
        if (refresh != null) {
            credenciais.remove(resumo(refresh));
        }
    }

    public ResponseCookie cookie(String refresh) {
        return ResponseCookie.from(REFRESH_COOKIE, refresh == null ? "" : refresh)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/usuarios")
                .maxAge(refresh == null ? Duration.ZERO : validadeRefresh)
                .build();
    }

    public Long usuarioId() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null || !(autenticacao.getPrincipal() instanceof Long id)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado.");
        }
        return id;
    }

    private Usuario usuarioDaCredencial(String chave) {
        Credencial credencial = chave == null ? null : credenciais.get(chave);
        if (credencial == null) {
            return null;
        }
        if (credencial.expiraEm().isAfter(Instant.now())) {
            Usuario usuario = usuarios.findById(credencial.usuarioId()).orElse(null);
            if (usuario != null && credencial.hashSenha().equals(usuario.getSenha())) {
                return usuario;
            }
        }
        credenciais.remove(chave, credencial);
        return null;
    }

    private String resumo(String refresh) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(refresh.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException(erro);
        }
    }

    private record Credencial(long usuarioId, String hashSenha, Instant expiraEm) {}

    public record RespostaAutenticacao(String accessToken, Usuario usuario) {}
}
