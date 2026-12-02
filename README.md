# Astrotech - sistema de gestão financeira pessoal e compartilhada

o Astrotech é um sistema desenvolvido para um trabalho acadêmico, com o objetivo de ajudar no controle financeiro pessoal e compartilhado.

nele, o usuário pode cadastrar suas receitas e despesas, acompanhar seus gastos, criar carteiras e compartilhá-las com outras pessoas.

## funcionalidades

- cadastro e login de usuários
- alteração de dados do perfil e senha
- recuperação de senha por e-mail
- criação de carteiras pessoais e compartilhadas
- envio de convites para compartilhar carteiras
- controle de permissões das carteiras (dono, editor e visualizador)
- cadastro de receitas, despesas e categorias
- dashboard com gráficos e informações financeiras
- notificações em tempo real
- geração de relatórios em PDF
- chat com inteligência artificial (Astro IA)
- instalação do sistema como aplicativo (PWA)

## tecnologias utilizadas

### backend

- Java 17
- Spring Boot
- Spring Security
- Spring Data JPA
- Hibernate
- JWT
- BCrypt
- OpenPDF
- Swagger/OpenAPI
- Maven

### frontend

- React
- Vite
- JavaScript
- CSS
- PrimeReact
- Axios
- Chart.js
- React Router
- Vite PWA

### banco de dados

- MariaDB no ambiente local
- MySQL no ambiente de produção

### outras tecnologias

- Gemini API
- SSE (Server-Sent Events)
- Docker
- JUnit
- MockMvc
- H2

## organização do projeto

o projeto foi dividido em frontend e backend, sendo que a comunicação entre eles é feita através de uma API REST.

### backend

- `controller`: recebe as requisições do frontend
- `service`: contém as regras de negócio e verificações de segurança
- `repository`: realiza as consultas no banco de dados
- `entity`: contém as entidades do sistema
- `dto`: utilizado para receber e retornar dados
- `security`: contém as configurações de autenticação e segurança
- `config`: configurações gerais do sistema

### frontend

- `pages`: telas do sistema
- `components`: componentes reutilizados nas telas
- `services`: comunicação com o backend
- `configs`: configurações do Axios e autenticação
- `style`: estilização das páginas

## como rodar o projeto

para rodar localmente é necessário ter:

- Java 17
- Node.js 22.12 ou superior compatível
- MariaDB ou MySQL
- Git

### clonando o projeto

```bash
git clone https://github.com/Gigii55/Sistema-Financeiro-Spring.git
```

### banco de dados

criar um banco de dados chamado `sistema_financeiro`.

```sql
CREATE DATABASE sistema_financeiro;
```

as tabelas são criadas e atualizadas pelo Hibernate.

também é necessário configurar os dados de conexão com o banco antes de iniciar o backend.

### backend

entrar na pasta do backend:

```bash
cd backend
```

configurar as variáveis de ambiente necessárias e executar:

```powershell
.\mvnw.cmd spring-boot:run
```

no Linux:

```bash
./mvnw spring-boot:run
```

o backend estará disponível em:

http://localhost:8080

### frontend

em outro terminal, entrar na pasta do frontend:

```bash
cd frontend
npm ci
npm run dev
```

o frontend estará disponível em:

http://localhost:5173

## variáveis de ambiente

as variáveis são utilizadas para evitar que senhas, chaves de API e outras informações importantes fiquem diretamente no código.

### backend

| variável | finalidade |
| --- | --- |
| `DB_HOST` | endereço do banco |
| `DB_PORT` | porta do banco |
| `DB_NAME` | nome do banco |
| `DB_USER` | usuário do banco |
| `SPRING_DATASOURCE_PASSWORD` | senha do banco |
| `SPRING_JPA_DATABASE_PLATFORM` | dialeto do banco utilizado |
| `JWT_SECRET_BASE64` | chave utilizada pelo JWT |
| `JWT_ACCESS_EXPIRATION` | tempo de validade do access token |
| `JWT_REFRESH_EXPIRATION` | tempo de validade do refresh token |
| `GEMINI_API_KEY` | chave da API do Gemini |
| `GEMINI_MODEL` | modelo utilizado pela IA |
| `GEMINI_TIMEOUT` | tempo limite da requisição para a IA |
| `GEMINI_RATE_LIMIT_MAX_REQUESTS` | limite de requisições da IA |
| `GEMINI_RATE_LIMIT_WINDOW` | intervalo do limite de requisições |
| `SPRING_MAIL_USERNAME` | e-mail utilizado para envio |
| `SPRING_MAIL_PASSWORD` | senha de aplicativo do e-mail |
| `SPRING_MAIL_HOST` | servidor SMTP |
| `SPRING_MAIL_PORT` | porta do servidor SMTP |
| `FRONTEND_URL` | endereço do frontend |
| `CORS_ADDITIONAL_ORIGINS` | endereços adicionais permitidos pelo CORS |
| `COOKIE_SECURE` | configuração de segurança do cookie |
| `COOKIE_SAME_SITE` | configuração do cookie entre sites |
| `PORT` | porta do backend |

### frontend

| variável | finalidade |
| --- | --- |
| `VITE_API_URL` | endereço da API do backend |

também é possível utilizar o arquivo `application-secrets.properties` para configurar as informações localmente.

existe um arquivo chamado `application-secrets-exemplo.properties` que pode ser utilizado como exemplo.

o arquivo com as informações reais está no `.gitignore` e não deve ser enviado para o GitHub.

### configuração do JWT

para gerar uma chave JWT no PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

o resultado deve ser colocado na variável `JWT_SECRET_BASE64`.

## comunicação em tempo real

para a comunicação em tempo real foi utilizado SSE (Server-Sent Events).

quando acontece alguma alteração em uma carteira compartilhada ou quando um usuário recebe um convite, o backend envia um evento para o frontend.

dessa forma, algumas informações são atualizadas sem precisar recarregar a página.

o endpoint utilizado é:

```http
GET /eventos
```

## relatórios

o sistema permite gerar relatórios financeiros em PDF na tela de transações.

é possível filtrar por:

- carteira
- período
- categoria
- tipo de transação

também é possível deixar as duas datas em branco para gerar um relatório de todo o período.

o relatório apresenta as receitas, despesas, saldo, transações e um resumo por categoria.

para gerar o PDF foi utilizada a biblioteca OpenPDF.

o endpoint utilizado é:

```http
GET /transacoes/relatorio
```

## inteligência artificial - Astro IA

foi utilizada a API do Gemini para criar um assistente financeiro dentro do sistema.

o Astro IA funciona como um chat, onde o usuário pode fazer perguntas sobre suas finanças, gastos, receitas e despesas.

a IA utiliza os dados das carteiras que o usuário possui permissão para acessar.

ela também pode dar sugestões de economia e ajudar na organização financeira.

a IA não pode cadastrar, alterar ou excluir informações do sistema.

o endpoint utilizado é:

```http
POST /astro-chat
```

para utilizar a IA é necessário gerar uma chave no Google AI Studio e configurar a variável `GEMINI_API_KEY` no backend.

https://aistudio.google.com/apikey

a chave não deve ser colocada no frontend ou enviada para o GitHub.

também foi implementado um limite de requisições para evitar o uso excessivo da API. por padrão, são permitidas 3 requisições a cada 15 minutos por usuário.

## PWA

o sistema também pode ser instalado como um aplicativo no computador ou celular.

para isso foi utilizado o `vite-plugin-pwa`.

a PWA possui:

- manifest
- service worker
- ícones do aplicativo
- cache de arquivos estáticos
- aviso de falta de conexão
- opção de instalação

algumas partes da interface podem ser abertas sem internet depois do primeiro acesso.

porém, as funcionalidades que precisam do backend, como login, transações, relatórios e inteligência artificial, precisam de conexão com a internet.

os dados financeiros e as respostas da API não são armazenados no cache do service worker.

para testar a PWA localmente:

```bash
npm run build
npm run preview
```

caso necessário, adicionar `http://localhost:4173` nas origens permitidas pelo CORS.

## segurança

durante o desenvolvimento foram implementadas algumas medidas de segurança seguindo as recomendações da OWASP.

- autenticação utilizando JWT
- senhas protegidas com BCrypt
- controle de acesso por perfil de usuário
- verificação de propriedade dos registros
- controle de permissões das carteiras compartilhadas
- validação dos dados no backend
- proteção contra SQL Injection através das consultas parametrizadas
- proteção contra XSS através da renderização segura dos textos
- configuração de CORS
- cabeçalhos HTTP de segurança
- refresh token armazenado em cookie HttpOnly
- proteção das rotas que utilizam o cookie de autenticação
- tokens de recuperação de senha com validade e uso único
- limite de tentativas de login e recuperação de senha
- utilização de variáveis de ambiente para proteger informações importantes

o access token fica armazenado em memória no frontend.

o refresh token é armazenado no servidor como um hash SHA-256. quando o backend é reiniciado, é necessário realizar o login novamente.

também foi implementado um limite de 10 requisições de login a cada 15 minutos por endereço de origem.

quando o limite é atingido, o backend retorna o status HTTP 429.

a recuperação de senha também possui limites para evitar o uso indevido.

## swagger

foi utilizado o Swagger/OpenAPI para documentar e facilitar os testes dos endpoints do backend.

para acessar localmente:

http://localhost:8080/swagger-ui.html

documentação em JSON:

http://localhost:8080/v3/api-docs

para testar os endpoints protegidos, é necessário realizar o login e colocar o access token na opção `Authorize` do Swagger.

a requisição de login deve possuir o cabeçalho:

```http
X-Auth-Request: 1
```

## testes

foram criados testes automatizados no backend para verificar algumas funcionalidades e regras de segurança do sistema.

entre os testes estão:

- autenticação e renovação de tokens
- permissões de usuários
- permissões das carteiras compartilhadas
- recuperação de senha
- limite de requisições
- geração de relatórios
- filtros dos relatórios
- comunicação em tempo real
- validação das mensagens do chat
- funcionamento do Swagger

os testes utilizam JUnit, MockMvc e um banco H2 em memória.

para executar os testes:

```powershell
cd backend
.\mvnw.cmd test
```

para verificar o build do frontend:

```bash
cd frontend
npm ci
npm run build
```

## deploy

o sistema está hospedado utilizando três serviços:

- Render: backend
- Vercel: frontend
- Filess.io: banco de dados MySQL

### Render

o backend utiliza Docker e está configurado para realizar o deploy através da branch `aula`.

as variáveis de ambiente do banco, JWT, Gemini e demais configurações ficam no Render.

link do backend:

https://sistema-financeiro-spring.onrender.com

link do Swagger:

https://sistema-financeiro-spring.onrender.com/swagger-ui.html

### Vercel

o frontend está hospedado na Vercel e também utiliza a branch `aula`.

configurações utilizadas:

- root directory: `frontend`
- framework: Vite
- build command: `npm run build`
- output directory: `dist`

a variável `VITE_API_URL` aponta para o backend hospedado no Render.

## limitações atuais

o plano gratuito do Render possui restrições para envio de e-mails através do SMTP. por isso, a recuperação de senha por e-mail pode não funcionar no ambiente de produção.

a inteligência artificial também depende dos limites e da disponibilidade da API do Gemini.

o funcionamento offline da PWA é limitado à interface e aos arquivos estáticos do sistema.

os limites de requisições e os refresh tokens são armazenados em memória no backend, sendo reiniciados junto com a aplicação.

credenciais que estiveram presentes em versões antigas do repositório devem ser substituídas.