# Integração do Astro IA com o Gemini

## Criar a chave

1. Acesse [Google AI Studio](https://aistudio.google.com/apikey) com uma conta Google.
2. Clique em **Create API key** e escolha ou crie um projeto.
3. Copie a chave e guarde-a como segredo. Não coloque a chave no Git, no frontend ou em arquivos públicos.

O modelo padrão é `gemini-3.5-flash-lite`, disponível no plano gratuito conforme a
[página oficial de preços](https://ai.google.dev/gemini-api/docs/pricing). A disponibilidade e os limites
podem mudar; consulte o painel de uso do AI Studio.

## Configuração local

No PowerShell, defina as variáveis antes de iniciar o backend:

```powershell
$env:GEMINI_API_KEY="sua-chave"
$env:GEMINI_MODEL="gemini-3.5-flash-lite"
cd backend
.\mvnw.cmd spring-boot:run
```

Somente `GEMINI_API_KEY` é obrigatória. Configurações opcionais:

| Variável | Padrão | Finalidade |
| --- | --- | --- |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Modelo utilizado pela API |
| `GEMINI_TIMEOUT` | `PT30S` | Timeout de conexão e leitura, no formato `Duration` |
| `GEMINI_RATE_LIMIT_MAX_REQUESTS` | `3` | Máximo de mensagens por usuário na janela |
| `GEMINI_RATE_LIMIT_WINDOW` | `PT15M` | Janela da limitação local |

Alternativamente, para desenvolvimento local, copie `application-secrets-exemplo.properties` para
`application-secrets.properties` e preencha `app.gemini.api-key`. O arquivo real de segredos não deve ser versionado.

## Configuração no deploy

Cadastre `GEMINI_API_KEY` como variável secreta no serviço que hospeda o backend. Cadastre também
`GEMINI_MODEL` se desejar substituir o modelo padrão. Não configure essas variáveis no build ou no ambiente do
React/Vite, pois variáveis do frontend podem ser expostas ao navegador.

Reinicie ou publique novamente somente o backend depois de configurar os segredos.

## Teste manual

1. Inicie o backend com `GEMINI_API_KEY` configurada.
2. Inicie o frontend com `npm run dev`.
3. Entre no sistema e abra o **Astro IA** pelo botão flutuante.
4. Pergunte quanto gastou neste mês e compare o total com as despesas das carteiras em que você é dono ou membro.
5. Envie uma pergunta de acompanhamento. Minimize o chat e reabra para conferir o histórico.
6. Faça mais consultas que o limite configurado e confirme que o chat informa o limite de requisições.

## Privacidade

O backend calcula receitas, despesas e saldo do mês até hoje, saldo acumulado e totais das dez maiores categorias
de despesa do mês. A consulta usa apenas carteiras em que a conta autenticada é dona ou membro.
O Gemini recebe esses totais, a pergunta e até quatro trocas anteriores. O histórico fica na memória do navegador.
Evite incluir dados pessoais ou credenciais nas mensagens.

No plano gratuito, o Google informa que os dados podem ser usados para melhoria dos produtos. Avalie essa condição
antes de usar dados reais sensíveis em produção.
