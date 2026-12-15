# HelpIF • Sistema de Chamados do IFRN

API REST em Java 21, Spring Boot, Spring Security, MapStruct e PostgreSQL 16. O Flyway aplica as migrações automaticamente.

## Executar

Com o Docker Desktop em execução, abra o terminal na raiz do repositório e rode

```sh
docker compose up
```

A primeira compilação baixa as dependências. Aguarde a inicialização da API em http://localhost:8080. Após editar o código, use `docker compose up --build`. Para parar sem apagar os dados, use `docker compose down`.

O primeiro início cria o ADMIN **admin@helpif.local** com senha **HelpIF-demo-2026**. Use essas credenciais apenas na demonstração local. Para outro ambiente, configure ADMIN_PASSWORD e DB_PASSWORD antes da primeira inicialização. Alterar ADMIN_PASSWORD depois não redefine a senha já gravada.

O arquivo .env é opcional. API_PORT e DB_PORT controlam as portas publicadas. JWT_TTL define a duração em segundos (3600 por padrão). JWT_SECRET aceita uma chave aleatória de pelo menos 32 bytes. Com a variável vazia, a API gera uma chave temporária e os tokens expiram ao reiniciar. Nunca versione o .env.

## Demonstração no Postman

Importe **HelpIF.postman_collection.json** e execute a coleção inteira na ordem indicada. Ajuste as variáveis base e adminSenha se tiver alterado os padrões. Cada execução cria novos emails. A coleção usa o setor COTIC (1) e a categoria Rede e Internet (2) da carga inicial.

1. Entre como ADMIN e cadastre um técnico.
2. Registre o solicitante, faça login e abra um chamado.
3. Tente assumir como solicitante. A resposta esperada é 403.
4. Entre como técnico, assuma o chamado, registre uma interação e informe a solução.
5. Consulte o histórico como solicitante e confira o status RESOLVIDO.

### Exemplo no PowerShell

```powershell
$base = 'http://localhost:8080'
$dados = @{email='admin@helpif.local'; senha='HelpIF-demo-2026'} | ConvertTo-Json
$login = Invoke-RestMethod "$base/auth/login" -Method Post -ContentType application/json -Body $dados
$headers = @{Authorization="Bearer $($login.token)"}
Invoke-RestMethod "$base/chamados" -Headers $headers
```

## Rotas

| Método e caminho | Acesso |
| --- | --- |
| POST /auth/registrar | Público. Cria SOLICITANTE com nome, email, matricula e senha |
| POST /auth/login | Público. Recebe email e senha e retorna token |
| GET, POST /setores e /categorias | ADMIN |
| GET, PUT, DELETE /setores/{id} e /categorias/{id} | ADMIN |
| PATCH /setores/{id} | ADMIN. Aceita nome ou sigla isoladamente |
| GET /setores/{id}/categorias | ADMIN |
| GET /usuarios, /usuarios/{id}, /usuarios/{id}/chamados | ADMIN |
| POST /usuarios | ADMIN. Cadastra técnico com nome, email, matricula, senha e setorId |
| PUT /usuarios/{id} | ADMIN. Atualiza o cadastro completo e reativa o técnico |
| DELETE /usuarios/{id} | ADMIN. Desativa o técnico |
| POST /chamados | SOLICITANTE |
| GET /chamados e /chamados/{id} | ADMIN vê todos, SOLICITANTE vê os próprios, TECNICO vê os do seu setor |
| PATCH /chamados/{id}/assumir | TECNICO do setor, sem corpo |
| POST /chamados/{id}/interacoes | SOLICITANTE dono ou TECNICO atribuído. Envie texto |
| PATCH /chamados/{id}/resolver | TECNICO atribuído do setor. Envie solucao |
| PATCH /chamados/{id}/cancelar | SOLICITANTE dono, apenas em ABERTO, sem corpo |

O JWT identifica o autor. A ausência de credenciais válidas gera 401 e a falta de permissão gera 403. As listagens aceitam page (começa em 0), size e sort. A abertura exige titulo, descricao, local e categoriaId. A prioridade padrão é MEDIA. O campo opcional patrimonio identifica o equipamento.

## Decisões e testes

A migração V3 preserva contas anteriores sem senha e as deixa inativas. O ADMIN pode reativar técnicos por PUT. Solicitantes antigos precisam de uma migração de credenciais para retomar o acesso. Em uma instalação nova, registre um novo email. A desativação e a transferência de técnico exigem que ele finalize os atendimentos pendentes. Categorias com chamados mantêm o setor para preservar o histórico.

Para estudar o fluxo, comece em SecurityConfig e JwtFilter. ChamadoService.verificarAcesso compara o usuário autenticado com o solicitante ou setor. O bloqueio de escrita em ChamadoRepository.buscarParaAtualizar evita duas atribuições simultâneas. Os mappers gerados ficam em target/generated-sources/annotations após a compilação.

Para executar os testes locais com JDK 21 e PostgreSQL em um banco de teste, defina DB_URL, DB_USERNAME, DB_PASSWORD e ADMIN_PASSWORD e execute `.\mvnw.cmd test` no Windows.
