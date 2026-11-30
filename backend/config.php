<?php
/**
 * Configuração da API "Açaí é Aqui".
 * Todos os endpoints incluem este arquivo: ele abre a conexão com o banco
 * e traz funções pequenas para ler o JSON enviado pelo app e responder em JSON.
 */

date_default_timezone_set('America/Sao_Paulo');

// ---- Dados de acesso ao MySQL (padrão do XAMPP; no MAMP a senha é "root") ----
const DB_HOST = '127.0.0.1';
const DB_PORT = 3306;          // MAMP costuma usar 8889
const DB_NOME = 'acai_e_aqui';
const DB_USUARIO = 'root';
const DB_SENHA = '';

const TAXA_ENTREGA = 5.00;

// Para demonstração: o status do pedido avança sozinho a cada N segundos.
// Quando existir um painel da loja, basta colocar false e atualizar o status por lá.
const AVANCO_AUTOMATICO = true;
const SEGUNDOS_POR_ETAPA = 20;

header('Content-Type: application/json; charset=utf-8');

function conectar(): PDO
{
    // ACAI_DSN permite trocar o banco sem mexer no código (usado só em testes)
    $dsn = getenv('ACAI_DSN') ?: sprintf(
        'mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4',
        DB_HOST, DB_PORT, DB_NOME
    );
    try {
        return new PDO($dsn, DB_USUARIO, DB_SENHA, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        ]);
    } catch (PDOException $e) {
        responderErro(500, 'Não foi possível conectar ao banco de dados.');
    }
}

/** Envia a resposta em JSON com o código HTTP informado e encerra o script. */
function responder(int $codigo, $dados): void
{
    http_response_code($codigo);
    echo json_encode($dados, JSON_UNESCAPED_UNICODE);
    exit;
}

/** Todas as respostas de erro têm o formato {"erro": "mensagem"}. */
function responderErro(int $codigo, string $mensagem): void
{
    responder($codigo, ['erro' => $mensagem]);
}

/** Lê o corpo da requisição (JSON) e devolve como array. */
function lerJson(): array
{
    $dados = json_decode(file_get_contents('php://input'), true);
    if (!is_array($dados)) {
        responderErro(400, 'Corpo da requisição deve ser um JSON válido.');
    }
    return $dados;
}

function exigirMetodo(string $metodo): void
{
    if ($_SERVER['REQUEST_METHOD'] !== $metodo) {
        responderErro(405, "Use o método $metodo neste endpoint.");
    }
}

function texto(array $dados, string $campo): string
{
    return trim((string)($dados[$campo] ?? ''));
}
