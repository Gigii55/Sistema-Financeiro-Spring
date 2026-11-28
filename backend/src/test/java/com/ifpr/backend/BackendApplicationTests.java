package com.ifpr.backend;

import static org.assertj.core.api.Assertions.assertThat;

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
class BackendApplicationTests {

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
