# Açaí é Aqui

App Android (Kotlin + Jetpack Compose) para pedidos de açaí, com back-end em PHP + MySQL.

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

## Como rodar o app

1. Abra o projeto no Android Studio e sincronize o Gradle.
2. Confira o endereço da API em
   `app/src/main/java/com/example/acaieaqui/data/remote/RetrofitClient.kt`:
   - Emulador + XAMPP: `http://10.0.2.2/acai-api/` (já configurado)
   - Emulador + MAMP: `http://10.0.2.2:8888/acai-api/`
   - Celular físico: `http://IP-DO-COMPUTADOR/acai-api/` (mesma rede Wi-Fi)
3. Rode no emulador e entre com `demo@acai.com` / `123456`.

As requisições e respostas aparecem no **Logcat** filtrando por `okhttp`.

## Endpoints

| Método | Endpoint | O que faz | RF |
|---|---|---|---|
| GET | `produtos.php` | Lista produtos com tamanhos e complementos | RF01, RF02 |
| POST | `cadastro.php` | Cria uma conta de cliente | — |
| POST | `login.php` | Autentica o cliente | — |
| POST | `pedidos.php` | Registra um pedido (preço recalculado no servidor) | RF03, RF04 |
| GET | `pedidos.php?id=N` | Consulta o status do pedido | RF05 |

Erros sempre voltam como `{"erro": "mensagem"}` com o código HTTP adequado (400, 401, 404, 405, 409, 500).

> Para demonstração, o status do pedido avança sozinho a cada 20 segundos
> (`AVANCO_AUTOMATICO` em `config.php`).
