package com.ifpr.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import com.ifpr.backend.entity.Usuario;

@Service
public class RecuperacaoSenhaService {

    private static final Logger log = LoggerFactory.getLogger(RecuperacaoSenhaService.class);

    @Autowired
    private TokenRedefinicaoSenhaService tokenService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private UsuarioService usuarioService;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    public void solicitarRecuperacao(String email) {
        if (email == null || email.isBlank() || email.length() > 150) {
            return;
        }

        tokenService.gerarToken(email.trim()).ifPresent(recuperacao -> {
            String link = UriComponentsBuilder.fromUriString(frontendUrl)
                    .pathSegment("codigo")
                    .queryParam("token", recuperacao.codigo())
                    .build().toUriString();
            try {
                emailService.enviarRecuperacaoSenha(recuperacao.email(), link);
            } catch (MailException erro) {
                log.warn("Falha ao enviar e-mail de redefinição de senha.");
            }
        });
    }

    @Transactional
    public void redefinirSenha(String codigo, String novaSenha) {
        Usuario usuario = tokenService.consumir(codigo);
        usuario.setSenha(usuarioService.codificarNovaSenha(novaSenha));
    }
}
