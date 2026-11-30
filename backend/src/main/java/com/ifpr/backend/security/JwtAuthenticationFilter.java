package com.ifpr.backend.security;

import java.io.IOException;
import java.util.List;

import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.repository.UsuarioRepository;
import com.ifpr.backend.service.AutenticacaoService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final AutenticacaoService autenticacao;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(
            AutenticacaoService autenticacao,
            UsuarioRepository usuarioRepository) {

        this.autenticacao = autenticacao;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (cabecalho != null && cabecalho.regionMatches(true, 0, "Bearer ", 0, 7)) {

            Long id = autenticacao.validarAcesso(cabecalho.substring(7));

            if (id != null) {

                Usuario usuario = usuarioRepository.findById(id).orElse(null);

                if (usuario != null && usuario.getPerfil() != null) {

                    SimpleGrantedAuthority autoridade =
                        new SimpleGrantedAuthority("ROLE_" + usuario.getPerfil().name());

                    SecurityContextHolder.getContext().setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(
                            id, null, List.of(autoridade)));
                }
            }
        }

        chain.doFilter(request, response);
    }
}