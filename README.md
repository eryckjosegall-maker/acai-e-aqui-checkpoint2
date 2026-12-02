# Açaí é Aqui

App Android (Kotlin + Jetpack Compose) para pedidos de açaí, com back-end em PHP + MySQL.

Projeto Final de Desenvolvimento Mobile (IFES) · Eryck José Segall, Jefferson Castro Silva e Layslla Ivyes Kuffer Santos.

**O que o app faz:** login e cadastro · cardápio com busca e filtro · tamanho, complementos e quantidade ·
carrinho · envio do pedido · acompanhamento do status com notificação · histórico de pedidos · cancelamento ·
sessão salva no celular (não precisa entrar de novo ao reabrir o app).

```
acai-e-aqui/
├── app/        → aplicativo Android
└── backend/    → API PHP + script do banco (banco.sql)
```

## Como rodar a API (XAMPP ou MAMP)

1. Inicie o **Apache** e o **MySQL** no XAMPP/MAMP.
2. Abra o phpMyAdmin → aba **Importar** → selecione `backend/banco.sql` → **Executar**.
   Isso cria o banco `acai_e_aqui` com o cardápio e a conta de teste `demo@acai.com` / `123456`.
3. Copie a pasta `backend` para dentro do `htdocs` e renomeie para `acai-api`:
   - XAMPP: `/Applications/XAMPP/htdocs/acai-api/`
   - MAMP: `/Applications/MAMP/htdocs/acai-api/`
4. Se usar MAMP, edite `backend/config.php`: `DB_PORT = 8889` e `DB_SENHA = 'root'`.
5. Teste no navegador: <http://localhost/acai-api/produtos.php> (MAMP: `localhost:8888`).
   Deve aparecer o cardápio em JSON.
6. Abra o **painel da loja** em <http://localhost/acai-api/painel.php>. É por ele que a loja
   avança o status dos pedidos ("Em preparo", "Saiu para entrega"...) durante a demonstração.

> Atualizando do Checkpoint 2? Importe o `banco.sql` de novo (ele recria o banco com o status
> `CANCELADO`). Os pedidos antigos são apagados; no app, saia da conta e entre novamente.

## Como rodar o app

1. Abra o projeto no Android Studio e sincronize o Gradle.
2. Confira o endereço da API em
   `app/src/main/java/com/example/acaieaqui/data/remote/RetrofitClient.kt`:
   - Emulador + XAMPP: `http://10.0.2.2/acai-api/` (já configurado)
   - Emulador + MAMP: `http://10.0.2.2:8888/acai-api/`
   - Celular físico: `http://IP-DO-COMPUTADOR/acai-api/` (mesma rede Wi-Fi)
3. Rode no emulador e entre com `demo@acai.com` / `123456`.
4. No primeiro acesso, permita as **notificações** (Android 13+). Elas avisam quando o status do pedido muda.

As requisições e respostas aparecem no **Logcat** filtrando por `okhttp`.

## Endpoints

| Método | Endpoint | O que faz | RF |
|---|---|---|---|
| GET | `produtos.php` | Lista produtos com tamanhos e complementos | RF01, RF02 |
| POST | `cadastro.php` | Cria uma conta de cliente | — |
| POST | `login.php` | Autentica o cliente | — |
| POST | `pedidos.php` | Registra um pedido (preço recalculado no servidor) | RF03, RF04 |
| GET | `pedidos.php?id=N` | Consulta o pedido completo (status, itens, entrega) | RF05 |
| GET | `pedidos.php?usuario_id=N` | Histórico de pedidos do cliente | RF05 |
| PUT | `pedidos.php?id=N` | Cancela o pedido (só enquanto está "Recebido") | RF05 |
| — | `painel.php` | Página web da loja para avançar ou cancelar pedidos | — |

Erros sempre voltam como `{"erro": "mensagem"}` com o código HTTP adequado (400, 401, 403, 404, 405, 409, 500).

> Para testar sem o painel, coloque `AVANCO_AUTOMATICO = true` em `config.php`:
> o status passa a avançar sozinho a cada 20 segundos.

## Onde ficam os dados

- **Servidor (MySQL):** produtos, usuários (senha com hash) e pedidos.
- **Celular (SharedPreferences):** só o usuário logado e o número do último pedido, para o app
  reabrir já logado. A senha nunca é salva no celular.
- **Memória:** o carrinho, até o pedido ser enviado.

## Estrutura do app

```
app/src/main/java/com/example/acaieaqui/
├── data/
│   ├── AcaiRepository.kt      chamadas à API, tratamento de erros, JSON -> modelos
│   ├── remote/                Retrofit: endpoints, endereço do servidor, DTOs
│   └── local/SessaoLocal.kt   sessão salva no celular
├── model/                     modelos usados pelas telas
├── notificacao/               notificação de mudança de status
├── viewmodel/AppViewModel.kt  estado do app e regras
├── navigation/                rotas
└── ui/                        telas (login, home, detalhes, carrinho, finalizacao,
                               acompanhamento, historico) e componentes
```

## Credenciais

O repositório não contém senhas reais. `config.php` usa o usuário padrão do XAMPP (`root` sem senha),
que só funciona no computador local. A conta `demo@acai.com` / `123456` é apenas para demonstração.
