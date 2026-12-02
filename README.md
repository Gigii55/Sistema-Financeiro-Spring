# Astrotech — Sistema de Gestão Financeira Pessoal e Compartilhada

O Astrotech é um projeto acadêmico para registrar receitas e despesas, acompanhar saldos e compartilhar o controle financeiro de uma carteira. O painel reúne informações para que cada pessoa entenda sua movimentação e acompanhe as carteiras às quais tem acesso.

## Funcionalidades

- Cadastro, login, edição de perfil e recuperação de senha por e-mail.
- Carteiras pessoais e compartilhadas por convite, com papéis de dono, editor e visualizador.
- Categorias, receitas e despesas, com filtros, paginação e gráficos no painel.
- Notificações de alterações e convites via Server-Sent Events (SSE).
- Download de relatórios em PDF, com os filtros da tela de transações.
- Chat Astro IA, que usa Gemini e dados das carteiras acessíveis para responder a perguntas financeiras.
- PWA instalável com abertura da interface em modo offline.

## Tecnologias e arquitetura

O frontend é uma SPA em React 19 e Vite 8, com React Router, Axios, PrimeReact, Chart.js e Workbox via Vite PWA. O backend é uma API REST em Java 17 com Spring Boot 4.0.6, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Spring Mail, OpenPDF e Springdoc OpenAPI. O banco usa o driver MySQL e o dialeto MariaDB. Os testes usam JUnit, MockMvc e H2 em memória.

| Camada | Responsabilidade |
| --- | --- |
| `backend/.../controller` e `dto` | Rotas HTTP, parâmetros, validação e contratos de entrada e saída. |
| `backend/.../service` | Regras financeiras, permissões, autenticação, recuperação, SSE, e-mail, relatório e Gemini. |
| `backend/.../repository` e `entity` | Persistência JPA e modelo de usuários, carteiras, membros, convites, transações, categorias e tokens. |
| `backend/.../config` e `security` | CORS, filtros de segurança, JWT, limitação de requisições e documentação. |
| `frontend/src/pages` e `components` | Telas e componentes como painel, chat, rotas protegidas e instalação da PWA. |
| `frontend/src/services` e `configs` | Cliente da API, sessão em memória, renovação JWT e leitura do fluxo SSE. |

## Execução local

1. Instale Java 17, Node.js 22.12+ ou 24 LTS e MariaDB. Use o Maven Wrapper incluído no backend.
2. Crie um banco vazio chamado `sistema_financeiro` e uma conta de banco dedicada, com acesso ao banco e permissões para o Hibernate criar ou atualizar as tabelas. Configure `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` e `SPRING_DATASOURCE_PASSWORD` conforme o ambiente. A configuração existente usa `ddl-auto=update`.
3. Configure `JWT_SECRET_BASE64` e as demais variáveis das integrações que deseja usar. Execute na pasta `backend`:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Em Linux/macOS, rode `./mvnw spring-boot:run`.

4. Em outro terminal, a partir da raiz:

   ```sh
   cd frontend
   npm ci
   npm run dev
   ```

5. Acesse o frontend em [localhost:5173](http://localhost:5173) e use `http://localhost:8080` como base da API. Se alterar host ou porta, ajuste a origem e a URL da API em conjunto.

### Variáveis de ambiente

| Ambiente | Variáveis | Uso |
| --- | --- | --- |
| Backend | `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `SPRING_DATASOURCE_PASSWORD` | Conexão e credenciais do banco. Os padrões locais de host, porta, banco e usuário são `localhost`, `3306`, `sistema_financeiro` e `root`. |
| Backend | `JWT_SECRET_BASE64` | Obrigatória. Chave de pelo menos 32 bytes aleatórios, em Base64. |
| Backend | `JWT_ACCESS_EXPIRATION`, `JWT_REFRESH_EXPIRATION` | Opcionais. Durações ISO 8601, com padrões `PT15M` e `P7D`. |
| Backend | `FRONTEND_URL`, `CORS_ADDITIONAL_ORIGINS` | Origem principal usada para CORS e para montar o link de recuperação. Origens extras são opcionais, exatas e separadas por vírgulas. Informe esquema, host e porta quando aplicável, sem caminho nem barra final. |
| Backend | `COOKIE_SECURE`, `COOKIE_SAME_SITE` | Padrões locais `false` e `Lax`. Use `true` sob HTTPS e `None` se frontend e API estiverem em sites distintos. |
| Backend | `GEMINI_API_KEY`, `GEMINI_MODEL`, `GEMINI_TIMEOUT`, `GEMINI_RATE_LIMIT_MAX_REQUESTS`, `GEMINI_RATE_LIMIT_WINDOW` | A chave é necessária para o chat. Modelo, tempo limite e cotas são opcionais. Confira o modelo disponível para sua chave. A cota local padrão é três solicitações em 15 minutos por usuário. |
| Backend | `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | Conta e credencial SMTP para recuperação de senha. O remetente é a conta configurada. |
| Backend | `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `PORT` | Opcionais. SMTP padrão `smtp.gmail.com:587` com STARTTLS. Porta HTTP local padrão `8080`. |
| Frontend | `VITE_API_URL` | URL pública da API, definida antes do build. Variáveis `VITE_*` ficam acessíveis ao navegador. |

Para gerar a chave do JWT, use `openssl rand -base64 32` em um terminal privado. Para configuração local por arquivo, copie `backend/src/main/resources/application-secrets-exemplo.properties` para `application-secrets.properties` na mesma pasta, descomente as propriedades necessárias e preencha-as localmente. O backend lê esse arquivo quando iniciado a partir de `backend`. O arquivo local é ignorado pelo Git e excluído do pacote Maven e do contexto Docker. Para Gmail, use uma senha de app da conta SMTP.

## Tempo real, relatórios, IA e PWA

- **SSE:** o frontend abre `GET /eventos` com JWT Bearer via Axios/Fetch. O backend mantém o fluxo SSE por usuário e publica avisos ligados às carteiras e convites acessíveis. O frontend tenta reconectar após interrupções.
- **Relatórios:** a tela de transações chama `GET /transacoes/relatorio`, aplica filtros de carteira, tipo, categoria e datas e baixa o PDF gerado pelo OpenPDF.
- **Astro IA:** `POST /astro-chat` recebe mensagem e histórico da conversa. O backend valida a entrada, consulta movimentações das carteiras vinculadas à conta e envia contexto financeiro ao Gemini. Configure a chave no backend.
- **PWA:** rode `npm run build` e `npm run preview` para testar o manifesto e o service worker. Ao receber a opção do navegador, use **Instalar Astrotech** ou o menu de instalação. Após uma visita online, o Workbox permite reabrir a interface e seus recursos estáticos offline. Login, dados financeiros, sincronização de operações, relatórios e chat dependem da API online. Para testar o preview em `localhost:4173`, inclua essa origem em `CORS_ADDITIONAL_ORIGINS`.

## Swagger e testes

- [Swagger UI local](http://localhost:8080/swagger-ui.html) e [OpenAPI JSON](http://localhost:8080/v3/api-docs).
- Para experimentar a API protegida, cadastre uma conta, chame `POST /usuarios/login` com `X-Auth-Request: 1`, copie o campo `accessToken` e informe-o em **Authorize**. A listagem geral de usuários exige perfil de administrador.
- No backend, rode `.\mvnw.cmd test` no Windows ou `./mvnw test` em Linux/macOS. A suíte sobe um banco H2 em memória e simula o serviço de e-mail.
- No frontend, rode `npm ci` e `npm run build`. O build gera os arquivos estáticos em `dist`, incluindo o manifesto e o service worker.
- Em uma instância de testes recém-iniciada, envie dez logins inválidos consecutivos com JSON e o cabeçalho obrigatório. As tentativas retornam 401 e a décima primeira recebe 429 com `Retry-After`. Use as rotas de recuperação para verificar limites independentes e, com o SMTP configurado, solicite um link e confirme que ele funciona uma vez.

## Segurança e decisões técnicas

- Consultas JPA usam parâmetros vinculados. Validações limitam entradas relevantes, e o React renderiza texto, inclusive as respostas do chat, com escape padrão.
- O Spring Security restringe as rotas por autenticação e perfil. Os serviços verificam propriedade, vínculo e papel nas carteiras. As senhas usam BCrypt e o login migra senhas legadas aceitas.
- O JWT de acesso fica em memória no frontend. O refresh token aleatório vai em cookie HttpOnly e é armazenado em memória no servidor como resumo SHA-256. Logout, expiração e alteração de senha invalidam a credencial correspondente. O reinício do backend exige novo login.
- Requisições protegidas usam Bearer. As rotas que manipulam o cookie de refresh exigem `X-Auth-Request: 1`, o que provoca preflight em chamadas entre origens, e o CORS aceita origens explícitas. O Spring Security aplica cabeçalhos como `nosniff`, `DENY` e HSTS em requisições seguras. A política `no-referrer` protege o link de recuperação contra propagação pelo cabeçalho Referer.
- A recuperação devolve uma mensagem genérica, limita emissões para a mesma conta a uma por minuto e usa token aleatório com resumo SHA-256, validade de uma hora e consumo transacional.
- O limite em memória conta todos os POST por rota e endereço remoto em janelas de 15 minutos. Login e redefinição aceitam dez requisições cada, e solicitação de recuperação aceita cinco. O limite é por instância, reinicia com o processo e depende do endereço remoto que o servidor recebe atrás do proxy.

## Render e Vercel

O repositório não contém URLs de implantação confirmadas. No Render, use a raiz `backend` e o Dockerfile existente em uma instância. Configure banco, autenticação, CORS, e-mail e Gemini com as variáveis da tabela. O serviço usa a porta fornecida em `PORT`. Verifique se o endereço de origem visto pela API distingue clientes sem confiar em cabeçalhos de proxy enviados diretamente pelo cliente. O plano gratuito do Render bloqueia a saída SMTP na porta 587. [Documentação do Render sobre SMTP](https://render.com/articles/can-i-send-email-over-smtp-from-render)

Na Vercel, use a raiz `frontend`, o preset Vite, Node.js 22.12+ ou 24, `npm run build`, saída `dist` e `VITE_API_URL` apontando para a API HTTPS. O `vercel.json` inclui o fallback da SPA. Verifique refresh e logout nos navegadores suportados quando os cookies forem de terceiros. Domínios HTTPS do mesmo site permitem usar `Lax` se forem configurados para frontend e backend. [Documentação da Vercel sobre Vite](https://vercel.com/docs/frameworks/frontend/vite)

O arquivo histórico `backend/src.zip` continha credenciais. Rotacione as credenciais expostas, incluindo o segredo JWT legado e as credenciais SMTP correspondentes, e avalie a remoção do artefato do histórico e de suas cópias.

