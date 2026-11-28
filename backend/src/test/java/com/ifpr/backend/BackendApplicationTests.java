package com.ifpr.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.ifpr.backend.security.JwtService;
import com.jayway.jsonpath.JsonPath;

import com.ifpr.backend.entity.Usuario;
import com.ifpr.backend.repository.UsuarioRepository;
import com.ifpr.backend.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:seguranca;MODE=MySQL;NON_KEYWORDS=USUARIO",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class BackendApplicationTests {

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        byte[] chave = new byte[32];
        new SecureRandom().nextBytes(chave);
        String segredo = Base64.getEncoder().encodeToString(chave);
        registry.add("app.auth.jwt-secret", () -> segredo);
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void autenticaComBearerRenovaComCookieERevogaNoLogout() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setNome("Usuário JWT");
        usuario.setEmail("jwt@example.test");
        usuario.setSenha(encoder.encode("senha-teste"));
        usuarios.save(usuario);

        mvc.perform(get("/carteiras")).andExpect(status().isUnauthorized());

        var login = mvc.perform(post("/usuarios/login")
                .header("X-Auth-Request", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"jwt@example.test\",\"senha\":\"senha-teste\"}"))
                .andExpect(status().isOk())
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andExpect(cookie().path("refresh_token", "/usuarios"))
                .andExpect(cookie().doesNotExist("JSESSIONID"))
                .andExpect(jsonPath("$.usuario.senha").doesNotExist())
                .andReturn().getResponse();

        Cookie refresh = login.getCookie("refresh_token");
        String accessToken = JsonPath.read(login.getContentAsString(), "$.accessToken");

        mvc.perform(get("/carteiras").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
        mvc.perform(get("/carteiras").header("Authorization", "Bearer " + accessToken + "a"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/carteiras").header("Authorization", "Bearer " + refresh.getValue()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/usuarios/refresh").cookie(refresh))
                .andExpect(status().is4xxClientError());

        var renovacao = mvc.perform(post("/usuarios/refresh").header("X-Auth-Request", "1").cookie(refresh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.email").value("jwt@example.test"))
                .andReturn().getResponse();
        String renovado = JsonPath.read(renovacao.getContentAsString(), "$.accessToken");

        mvc.perform(post("/usuarios/logout").header("X-Auth-Request", "1").cookie(refresh))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("refresh_token", 0));
        mvc.perform(post("/usuarios/refresh").header("X-Auth-Request", "1").cookie(refresh))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/carteiras").header("Authorization", "Bearer " + renovado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejeitaJwtExpirado() {
        byte[] chave = new byte[32];
        new SecureRandom().nextBytes(chave);
        JwtService jwt = new JwtService(Base64.getEncoder().encodeToString(chave), Duration.ofSeconds(1));
        org.awaitility.Awaitility.await().until(() -> {
            String token = jwt.gerar(1, "credencial");
            return jwt.validar(token) != null;
        });
        String token = jwt.gerar(1, "credencial");
        org.awaitility.Awaitility.await().until(() -> jwt.validar(token) == null);
    }

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private UsuarioService service;

    @Autowired
    private PasswordEncoder encoder;

    @Test
    void migraSenhaLegadaAposLoginValidoEGravaAlteracaoComBCrypt() {
        Usuario usuario = new Usuario();
        usuario.setNome("Usuário de teste");
        usuario.setEmail("legado@example.test");
        usuario.setSenha("senha-antiga");
        long id = usuarios.save(usuario).getId();

        assertThat(service.login(usuario.getEmail(), "senha-errada")).isNull();
        assertThat(usuarios.findById(id).orElseThrow().getSenha()).isEqualTo("senha-antiga");

        assertThat(service.login(usuario.getEmail(), "senha-antiga")).isNotNull();
        String hash = usuarios.findById(id).orElseThrow().getSenha();
        assertThat(encoder.matches("senha-antiga", hash)).isTrue();
        assertThat(service.login(usuario.getEmail(), hash)).isNull();

        assertThat(service.alterarSenha(usuario.getEmail(), "senha-antiga", "senha-nova")).isTrue();
        assertThat(encoder.matches("senha-nova", usuarios.findById(id).orElseThrow().getSenha())).isTrue();
    }

	@Test
	void contextLoads() {
	}

}
