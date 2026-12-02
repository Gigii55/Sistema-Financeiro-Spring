package com.ifpr.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.net.URI;

import com.ifpr.backend.dto.AdicionarMembroDTO;
import com.ifpr.backend.entity.Carteira;
import com.ifpr.backend.entity.Categoria;
import com.ifpr.backend.entity.Transacao;
import com.ifpr.backend.entity.CarteiraMembro;
import com.ifpr.backend.entity.TokenRedefinicaoSenha;
import com.ifpr.backend.entity.enums.PapelCarteira;
import com.ifpr.backend.entity.enums.PerfilUsuario;
import com.ifpr.backend.entity.enums.TipoTransacao;
import com.ifpr.backend.repository.CarteiraRepository;
import com.ifpr.backend.repository.CarteiraMembroRepository;
import com.ifpr.backend.repository.CategoriaRepository;
import com.ifpr.backend.repository.TokenRedefinicaoSenhaRepository;
import com.ifpr.backend.repository.TransacaoRepository;
import com.ifpr.backend.service.CarteiraMembroService;
import com.ifpr.backend.service.EmailService;
import com.ifpr.backend.service.TransacaoService;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.ifpr.backend.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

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
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.config.import=optional:classpath:sem-configuracao-local.properties",
    "app.frontend.url=https://frontend.example.test",
    "app.gemini.api-key="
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
    void limitaLoginPorOrigemComResposta429() throws Exception {
        for (int i = 0; i < 11; i++) {
            var resposta = mvc.perform(post("/usuarios/login").header("X-Auth-Request", "1")
                    .header("X-Forwarded-For", "198.51.100." + (i + 1))
                    .with(request -> {
                        request.setRemoteAddr("203.0.113.10");
                        return request;
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"email":"desconhecido@example.test","senha":"senha-errada"}
                            """));
            resposta.andExpect(status().is(i < 10 ? 401 : 429));
            if (i == 10) {
                resposta.andExpect(header().exists("Retry-After"));
            }
        }
        String email = "limite-isolado@example.test";
        cadastrar(email);
        assertThat(login(email, "senha-teste")).isNotBlank();
    }

    @Test
    void limitaSolicitacaoEConsumoDeRecuperacaoSeparadamente() throws Exception {
        for (int i = 0; i < 11; i++) {
            if (i <= 5) {
                mvc.perform(post("/recuperacao-senha/solicitar")
                        .with(request -> {
                            request.setRemoteAddr("203.0.113.11");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"desconhecido@example.test"}
                                """)).andExpect(status().is(i < 5 ? 200 : 429));
            }
            mvc.perform(post("/recuperacao-senha/redefinir")
                    .with(request -> {
                        request.setRemoteAddr("203.0.113.11");
                        return request;
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"token":"invalido","novaSenha":"senha-teste"}
                            """)).andExpect(status().is(i < 10 ? 400 : 429));
        }
    }

    @Test
    void verificaCorsCabecalhosESwaggerSemLiberarApi() throws Exception {
        mvc.perform(options("/usuarios/refresh")
                .header("Origin", "https://frontend.example.test")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "X-Auth-Request"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://frontend.example.test"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
        mvc.perform(options("/usuarios/refresh")
                .header("Origin", "https://outra-origem.example.test")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "X-Auth-Request"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/usuarios/login'].post.responses['429']").exists())
                .andExpect(jsonPath("$.paths['/carteiras'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/transacoes/relatorio'].get.responses['200'].content['application/pdf']").exists())
                .andExpect(jsonPath("$.paths['/eventos'].get.responses['200'].content['text/event-stream']").exists());
        mvc.perform(get("/carteiras")).andExpect(status().isUnauthorized());
    }

    @Test
    void geraPdfEAbreSseParaUsuarioAutenticado() throws Exception {
        String email = "relatorio-e-eventos@example.test";
        cadastrar(email);
        String bearer = "Bearer " + login(email, "senha-teste");
        var pdf = mvc.perform(get("/transacoes/relatorio").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        var sse = mvc.perform(get("/eventos").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();
        assertThat(sse.getResponse().getContentAsString()).contains("event:conectado");
    }

    @Autowired
    private TransacaoRepository registrosFinanceiros;

    @Test
    @Transactional
    void relatorioIncluiAmbosOsTiposEAplicaFiltrosSemExporCarteirasPrivadas() throws Exception {
        Usuario titular = cadastrar("relatorio-titular@example.test");
        Usuario terceiro = cadastrar("relatorio-terceiro@example.test");
        Carteira pessoal = carteiras.buscarCarteirasDoUsuario(titular.getId()).get(0);
        Carteira privada = carteiras.buscarCarteirasDoUsuario(terceiro.getId()).get(0);
        Carteira compartilhada = new Carteira();
        compartilhada.setNome("Carteira Compartilhada");
        compartilhada.setDono(terceiro);
        compartilhada = carteiras.save(compartilhada);
        CarteiraMembro vinculo = new CarteiraMembro();
        vinculo.setCarteira(compartilhada);
        vinculo.setUsuario(titular);
        vinculo.setPapel(PapelCarteira.VISUALIZADOR);
        vinculos.save(vinculo);

        Categoria mercado = new Categoria();
        mercado.setUsuario(titular);
        mercado.setNome("Mercado");
        mercado.setTipo(TipoTransacao.DESPESA);
        mercado.setIcone("pi pi-tag");
        mercado.setCor("#44aa8b");
        mercado = categorias.save(mercado);
        Categoria salario = new Categoria();
        salario.setUsuario(titular);
        salario.setNome("Trabalho");
        salario.setTipo(TipoTransacao.RECEITA);
        salario.setIcone("pi pi-tag");
        salario.setCor("#44aa8b");
        salario = categorias.save(salario);
        LocalDate inicio = LocalDate.of(2026, 5, 1);
        LocalDate fim = inicio.plusDays(3);
        registrosFinanceiros.saveAll(List.of(
                registro(pessoal, titular, salario, TipoTransacao.RECEITA, "Salário", "1500.25", inicio),
                registro(pessoal, titular, null, TipoTransacao.DESPESA, "Despesa sem vínculo", "20.10", fim),
                registro(pessoal, titular, mercado, TipoTransacao.DESPESA, "Compra no mercado", "180.15", fim),
                registro(compartilhada, terceiro, null, TipoTransacao.RECEITA, "Receita compartilhada", "200.00", fim),
                registro(privada, terceiro, null, TipoTransacao.DESPESA, "Despesa privada", "900.00", fim),
                registro(pessoal, titular, mercado, TipoTransacao.DESPESA, "Despesa fora do período", "999.00", fim.plusDays(1))));

        String bearer = "Bearer " + login(titular.getEmail(), "senha-teste");
        String geral = textoRelatorio(bearer, get("/transacoes/relatorio")
                .param("dataInicio", inicio.toString()).param("dataFim", fim.toString()));
        assertThat(geral).contains("Salário", "Despesa sem vínculo", "Compra no mercado", "Receita compartilhada",
                "R$ 1.700,25", "R$ 200,25", "R$ 1.500,00", "Sem categoria", "R$ -180,15")
                .contains("R$ -20,10", "Receita R$ 1.500,25")
                .doesNotContain("Despesa privada", "Despesa fora do período");

        String carteiraId = pessoal.getId().toString();
        String despesas = textoRelatorio(bearer, get("/transacoes/relatorio")
                .param("carteiraId", carteiraId).param("tipo", "DESPESA")
                .param("dataInicio", inicio.toString()).param("dataFim", fim.toString()));
        assertThat(despesas).contains("Compra no mercado", "Despesa sem vínculo", "R$ -200,25")
                .doesNotContain("Salário", "Receita compartilhada", "Despesa fora do período");

        String receitas = textoRelatorio(bearer, get("/transacoes/relatorio")
                .param("carteiraId", carteiraId).param("tipo", "RECEITA"));
        assertThat(receitas).contains("Salário", "R$ 1.500,25").doesNotContain("Receita compartilhada", "Compra no mercado");

        String categoria = textoRelatorio(bearer, get("/transacoes/relatorio")
                .param("categoriaId", Long.toString(mercado.getId()))
                .param("dataInicio", inicio.toString()).param("dataFim", fim.toString()));
        assertThat(categoria).contains("Compra no mercado", "R$ -180,15")
                .doesNotContain("Despesa sem vínculo", "Despesa fora do período");

        mvc.perform(get("/transacoes/relatorio").header("Authorization", bearer)
                .param("carteiraId", privada.getId().toString())).andExpect(status().isForbidden());
        mvc.perform(get("/transacoes/relatorio").header("Authorization", bearer)
                .param("dataInicio", fim.toString()).param("dataFim", inicio.toString())).andExpect(status().isBadRequest());
        mvc.perform(get("/transacoes/relatorio").header("Authorization", bearer)
                .param("dataInicio", inicio.toString())).andExpect(status().isBadRequest());
        mvc.perform(get("/transacoes/relatorio").header("Authorization", bearer)
                .param("categoriaId", Long.toString(Long.MAX_VALUE))).andExpect(status().isBadRequest());
        mvc.perform(get("/transacoes/paginado").header("Authorization", bearer)
                .param("carteiraId", carteiraId).param("size", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[*].tipo").value(
                        org.hamcrest.Matchers.hasItems("RECEITA", "DESPESA")));
    }

    @Test
    @Transactional
    void relatorioLongoRepeteCabecalhoEConservaTodasAsTransacoes() throws Exception {
        Usuario titular = cadastrar("relatorio-longo@example.test");
        Carteira carteira = carteiras.buscarCarteirasDoUsuario(titular.getId()).get(0);
        LocalDate dia = LocalDate.of(2026, 5, 1);
        registrosFinanceiros.saveAll(IntStream.rangeClosed(1, 65)
                .mapToObj(numero -> registro(carteira, titular, null, TipoTransacao.DESPESA,
                        "Item %03d".formatted(numero) + " - descrição extensa para testar a quebra de linha na tabela do relatório.",
                        "10.00", dia))
                .toList());
        String bearer = "Bearer " + login(titular.getEmail(), "senha-teste");
        byte[] pdf = gerarRelatorio(bearer, get("/transacoes/relatorio"));
        PdfReader leitor = new PdfReader(pdf);
        try {
            assertThat(leitor.getNumberOfPages()).isGreaterThan(1);
            PdfTextExtractor texto = new PdfTextExtractor(leitor);
            StringBuilder completo = new StringBuilder();
            for (int pagina = 1; pagina <= leitor.getNumberOfPages(); pagina++) {
                String conteudo = texto.getTextFromPage(pagina);
                if (conteudo.contains("Item ")) {
                    assertThat(conteudo).contains("Transações", "Data", "Descrição", "Categoria", "Tipo", "Valor");
                }
                completo.append(conteudo);
            }
            for (int numero = 1; numero <= 65; numero++) {
                assertThat(completo.toString()).containsOnlyOnce("Item %03d".formatted(numero));
            }
            assertThat(completo.toString()).contains("Resumo por categoria", "R$ -650,00");
        } finally {
            leitor.close();
        }
    }

    private Transacao registro(Carteira carteira, Usuario autor, Categoria categoria, TipoTransacao tipo,
            String descricao, String valor, LocalDate dia) {
        Transacao transacao = new Transacao();
        transacao.setCarteira(carteira);
        transacao.setCriadoPor(autor);
        transacao.setCategoria(categoria);
        transacao.setTipo(tipo);
        transacao.setDescricao(descricao);
        transacao.setValor(new BigDecimal(valor));
        transacao.setData(dia);
        return transacao;
    }

    private byte[] gerarRelatorio(String bearer, MockHttpServletRequestBuilder requisicao) throws Exception {
        return mvc.perform(requisicao.header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
    }

    private String textoRelatorio(String bearer, MockHttpServletRequestBuilder requisicao) throws Exception {
        PdfReader leitor = new PdfReader(gerarRelatorio(bearer, requisicao));
        try {
            assertThat(leitor.getNumberOfPages()).isEqualTo(1);
            return new PdfTextExtractor(leitor).getTextFromPage(1).replaceAll("\\s+", " ");
        } finally {
            leitor.close();
        }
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
    void migraSenhaLegadaAposLoginValidoEGravaAlteracaoComBCrypt() throws Exception {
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

        String token = login(usuario.getEmail(), "senha-antiga");
        mvc.perform(put("/usuarios/senha").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"legado@example.test","senhaAtual":"senha-antiga","novaSenha":"senha-nova"}
                        """))
                .andExpect(status().isOk());
        assertThat(encoder.matches("senha-nova", usuarios.findById(id).orElseThrow().getSenha())).isTrue();
    }


    @Autowired
    private CarteiraRepository carteiras;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private CarteiraMembroService membros;

    @Autowired
    private TokenRedefinicaoSenhaRepository tokens;

    @Autowired
    private CarteiraMembroRepository vinculos;

    @MockitoBean
    private EmailService emailService;

    @Test
    void cadastroCriaCarteiraComDonoEProtegeAcessoDeTerceiros() throws Exception {
        Usuario dono = cadastrar("dono@example.test");
        Usuario terceiro = cadastrar("terceiro@example.test");
        var carteira = carteiras.buscarCarteirasDoUsuario(dono.getId()).get(0);
        String bearerTerceiro = "Bearer " + login(terceiro.getEmail(), "senha-teste");
        String bearerDono = "Bearer " + login(dono.getEmail(), "senha-teste");
        mvc.perform(get("/carteira-membros/carteira/{id}", carteira.getId())
                .header("Authorization", bearerDono))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].papel").value("DONO"));
        mvc.perform(get("/carteira-membros/carteira/{id}", carteira.getId())
                .param("usuarioId", Long.toString(dono.getId())).header("Authorization", bearerTerceiro))
                .andExpect(status().isForbidden());
        mvc.perform(get("/carteiras/{id}", carteira.getId()).header("Authorization", bearerTerceiro))
                .andExpect(status().isForbidden());
        mvc.perform(get("/transacoes/paginado").param("carteiraId", carteira.getId().toString())
                .param("usuarioId", Long.toString(dono.getId())).header("Authorization", bearerTerceiro))
                .andExpect(status().isForbidden());
        mvc.perform(get("/usuarios/{id}", dono.getId()).header("Authorization", bearerTerceiro))
                .andExpect(status().isForbidden());
    }

    @Test
    void categoriasUsamUsuarioAutenticadoEPreservamListagemDeAdmin() throws Exception {
        Usuario dono = cadastrar("categoria-dono@example.test");
        Usuario terceiro = cadastrar("categoria-outro@example.test");
        Usuario admin = cadastrar("categoria-admin@example.test");
        admin.setPerfil(PerfilUsuario.ADMIN);
        usuarios.save(admin);

        Categoria categoria = new Categoria();
        categoria.setUsuario(dono);
        categoria.setNome("Categoria privada");
        categoria.setTipo(TipoTransacao.DESPESA);
        categoria.setIcone("tag");
        categoria.setCor("#123456");
        categorias.save(categoria);

        mvc.perform(get("/categorias").header("Authorization", "Bearer " + login(dono.getEmail(), "senha-teste")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(categoria.getId()));
        mvc.perform(get("/categorias").param("usuarioId", Long.toString(dono.getId()))
                .header("Authorization", "Bearer " + login(terceiro.getEmail(), "senha-teste")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/categorias").header("Authorization", "Bearer " + login(admin.getEmail(), "senha-teste")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(categoria.getId()));
    }

    @Test
    void somenteDonoOuAdminGerenciaMembrosEOPapelDonoFicaProtegido() throws Exception {
        Usuario dono = cadastrar("membros-dono@example.test");
        Usuario editor = cadastrar("membros-editor@example.test");
        Usuario admin = cadastrar("membros-admin@example.test");
        admin.setPerfil(PerfilUsuario.ADMIN);
        usuarios.save(admin);
        UUID carteiraId = carteiras.buscarCarteirasDoUsuario(dono.getId()).get(0).getId();
        AdicionarMembroDTO dados = new AdicionarMembroDTO();
        dados.setEmail(editor.getEmail());
        dados.setPapel(PapelCarteira.EDITOR);
        try {
            autenticarComo(editor);
            assertThatThrownBy(() -> membros.adicionarMembro(carteiraId, dados))
                    .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
            autenticarComo(dono);
            assertThat(membros.adicionarMembro(carteiraId, dados).getPapel()).isEqualTo(PapelCarteira.EDITOR);
            assertThatThrownBy(() -> membros.alterarPapel(carteiraId, editor.getId(), PapelCarteira.DONO))
                    .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400");
            autenticarComo(editor);
            assertThatThrownBy(() -> membros.alterarPapel(carteiraId, editor.getId(), PapelCarteira.VISUALIZADOR))
                    .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
            assertThatThrownBy(() -> membros.removerMembro(carteiraId, dono.getId()))
                    .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
            autenticarComo(admin);
            assertThat(membros.alterarPapel(carteiraId, editor.getId(), PapelCarteira.VISUALIZADOR).getPapel())
                    .isEqualTo(PapelCarteira.VISUALIZADOR);
            assertThatThrownBy(() -> membros.removerMembro(carteiraId, dono.getId()))
                    .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
            membros.removerMembro(carteiraId, editor.getId());
            autenticarComo(dono);
            assertThat(membros.buscarMembrosDaCarteira(carteiraId)).hasSize(1);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void recuperacaoArmazenaResumoEConsomeTokenUmaVezMesmoEmParalelo() throws Exception {
        Usuario usuario = cadastrar("redefinicao@example.test");
        String bearer = "Bearer " + login(usuario.getEmail(), "senha-teste");
        String codigo = solicitarLink(usuario.getEmail());
        var salvo = tokens.findAll().stream()
                .filter(token -> token.getUsuario().getId() == usuario.getId()).findFirst().orElseThrow();
        assertThat(salvo.getToken()).isEqualTo(resumoSha256(codigo).substring(0, 36)).isNotEqualTo(codigo);
        assertThat(redefinir(codigo, "")).isEqualTo(400);

        var executor = Executors.newFixedThreadPool(2);
        var largada = new CountDownLatch(1);
        try {
            var primeira = executor.submit(() -> {
                largada.await();
                return redefinir(codigo, "senha-nova-1");
            });
            var segunda = executor.submit(() -> {
                largada.await();
                return redefinir(codigo, "senha-nova-2");
            });
            largada.countDown();
            assertThat(List.of(primeira.get(10, TimeUnit.SECONDS), segunda.get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 400);
        } finally {
            executor.shutdownNow();
        }

        assertThat(service.login(usuario.getEmail(), "senha-teste")).isNull();
        assertThat(redefinir(codigo, "outra-senha")).isEqualTo(400);
        mvc.perform(get("/carteiras").header("Authorization", bearer)).andExpect(status().isUnauthorized());
    }

    @Test
    void aceitaLinkValidoEmitidoComResumoCompleto() throws Exception {
        Usuario usuario = cadastrar("redefinicao-resumo-completo@example.test");
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        TokenRedefinicaoSenha antigo = new TokenRedefinicaoSenha();
        antigo.setUsuario(usuario);
        antigo.setToken(resumoSha256(codigo));
        antigo.setExpiraEm(LocalDateTime.now().plusMinutes(10));
        tokens.save(antigo);

        assertThat(redefinir(codigo, "senha-atualizada")).isEqualTo(200);
        assertThat(redefinir(codigo, "outra-senha")).isEqualTo(400);
        assertThat(service.login(usuario.getEmail(), "senha-atualizada")).isNotNull();
    }

    private String resumoSha256(String codigo) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(codigo.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void trocaNormalDeSenhaInvalidaLinkJaEmitido() throws Exception {
        Usuario usuario = cadastrar("invalidate-reset@example.test");
        String codigo = solicitarLink(usuario.getEmail());
        String bearer = "Bearer " + login(usuario.getEmail(), "senha-teste");
        mvc.perform(put("/usuarios/senha").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"invalidate-reset@example.test","senhaAtual":"senha-teste","novaSenha":"senha-nova"}
                        """))
                .andExpect(status().isOk());
        assertThat(redefinir(codigo, "outra-senha")).isEqualTo(400);
    }

    @Test
    void rejeitaLinkExpiradoELegadoSemAlterarSenha() throws Exception {
        Usuario usuario = cadastrar("expirado@example.test");
        String codigo = solicitarLink(usuario.getEmail());
        var emitido = tokens.findAll().stream()
                .filter(token -> token.getUsuario().getId() == usuario.getId()).findFirst().orElseThrow();
        emitido.setExpiraEm(LocalDateTime.now().minusMinutes(1));
        tokens.save(emitido);
        assertThat(redefinir(codigo, "senha-nova")).isEqualTo(400);

        TokenRedefinicaoSenha legado = new TokenRedefinicaoSenha();
        legado.setUsuario(usuario);
        legado.setToken(UUID.randomUUID().toString());
        legado.setExpiraEm(LocalDateTime.now().plusMinutes(10));
        tokens.save(legado);
        assertThat(redefinir(legado.getToken(), "senha-nova")).isEqualTo(400);
        assertThat(service.login(usuario.getEmail(), "senha-teste")).isNotNull();
    }

    @Test
    void transacaoExigeEditorOuDonoRealDaCarteira() throws Exception {
        Usuario dono = cadastrar("transacao-dono@example.test");
        Usuario outro = cadastrar("transacao-membro@example.test");
        var carteira = carteiras.buscarCarteirasDoUsuario(dono.getId()).get(0);
        String bearer = "Bearer " + login(outro.getEmail(), "senha-teste");
        var vinculo = new CarteiraMembro();
        vinculo.setUsuario(outro);
        vinculo.setCarteira(carteira);
        vinculo.setPapel(PapelCarteira.DONO);
        vinculo = vinculos.save(vinculo);

        String corpo = """
                {"carteira":{"id":"%s"},"criadoPor":{"id":%d},"tipo":"RECEITA","valor":12,"data":"2026-01-01"}
                """.formatted(carteira.getId(), dono.getId());
        mvc.perform(post("/transacoes").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().isForbidden());
        vinculo.setPapel(PapelCarteira.EDITOR);
        vinculos.save(vinculo);
        mvc.perform(post("/transacoes").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.criadoPor.id").value(outro.getId()));
    }

    @Autowired
    private TransacaoService transacoes;

    @Test
    void chatExigeAutenticacaoEValidaMensagemEHistorico() throws Exception {
        String corpo = "{\"mensagem\":\"Quanto gastei neste mês?\"}";
        mvc.perform(post("/astro-chat").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnauthorized());

        Usuario usuario = cadastrar("astro-chat@example.test");
        String bearer = "Bearer " + login(usuario.getEmail(), "senha-teste");
        mvc.perform(post("/astro-chat").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                .content("{\"mensagem\":\"" + "a".repeat(1001) + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/astro-chat").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"mensagem":"Quanto gastei?","historico":[{"pergunta":" ","resposta":"ok"}]}
                    """))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/astro-chat").header("Authorization", bearer).contentType(MediaType.APPLICATION_JSON)
                .content(corpo))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void consultaDoChatRespeitaVinculoMesmoParaAdministrador() throws Exception {
        Usuario dono = cadastrar("astro-dono@example.test");
        Usuario admin = cadastrar("astro-admin@example.test");
        admin.setPerfil(PerfilUsuario.ADMIN);
        usuarios.save(admin);

        var carteira = carteiras.buscarCarteirasDoUsuario(dono.getId()).get(0);
        mvc.perform(post("/transacoes")
                .header("Authorization", "Bearer " + login(dono.getEmail(), "senha-teste"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"carteira":{"id":"%s"},"criadoPor":{"id":%d},"tipo":"RECEITA","valor":80,"data":"2026-01-10"}
                    """.formatted(carteira.getId(), dono.getId())))
                .andExpect(status().isOk());

        LocalDate fim = LocalDate.of(2026, 1, 10);
        assertThat(transacoes.buscarDasCarteirasDoUsuarioAte(dono.getId(), fim)).hasSize(1);
        assertThat(transacoes.buscarDasCarteirasDoUsuarioAte(dono.getId(), fim.minusDays(1))).isEmpty();
        assertThat(transacoes.buscarDasCarteirasDoUsuarioAte(admin.getId(), fim)).isEmpty();

        var vinculo = new CarteiraMembro();
        vinculo.setUsuario(admin);
        vinculo.setCarteira(carteira);
        vinculo.setPapel(PapelCarteira.VISUALIZADOR);
        vinculo = vinculos.save(vinculo);
        assertThat(transacoes.buscarDasCarteirasDoUsuarioAte(admin.getId(), fim)).hasSize(1);
        vinculos.delete(vinculo);
        assertThat(transacoes.buscarDasCarteirasDoUsuarioAte(admin.getId(), fim)).isEmpty();
    }

    private Usuario cadastrar(String email) throws Exception {
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome":"Pessoa de teste","email":"%s","senha":"senha-teste","perfil":"ADMIN"}
                        """.formatted(email)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("USUARIO"));
        return usuarios.findByEmail(email).orElseThrow();
    }

    private String login(String email, String senha) throws Exception {
        var resposta = mvc.perform(post("/usuarios/login").header("X-Auth-Request", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .with(request -> {
                    request.setRemoteAddr("192.0.2." + (1 + Math.floorMod(email.hashCode(), 250)));
                    return request;
                })
                .content("""
                        {"email":"%s","senha":"%s"}
                        """.formatted(email, senha)))
                .andExpect(status().isOk()).andReturn().getResponse();
        return JsonPath.read(resposta.getContentAsString(), "$.accessToken");
    }

    private void autenticarComo(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(usuario.getId(), null, List.of()));
    }

    private String solicitarLink(String email) throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/recuperacao-senha/solicitar")
                    .with(request -> {
                        request.setRemoteAddr("198.51.100." + (1 + Math.floorMod(email.hashCode(), 250)));
                        return request;
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"email":"%s"}
                            """.formatted(email))).andExpect(status().isOk());
        }
        var link = ArgumentCaptor.forClass(String.class);
        verify(emailService).enviarRecuperacaoSenha(eq(email), link.capture());
        URI uri = URI.create(link.getValue());
        assertThat(uri.getHost()).isEqualTo("frontend.example.test");
        assertThat(uri.getPath()).isEqualTo("/codigo");
        return uri.getQuery().substring("token=".length());
    }

    private int redefinir(String token, String senha) throws Exception {
        return mvc.perform(post("/recuperacao-senha/redefinir").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"token":"%s","novaSenha":"%s"}
                        """.formatted(token, senha))).andReturn().getResponse().getStatus();
    }

	@Test
	void contextLoads() {
	}

}
