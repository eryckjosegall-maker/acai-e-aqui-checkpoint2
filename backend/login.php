<?php
/**
 * POST /login.php
 * Corpo: {"email": "...", "senha": "..."}
 * Resposta 200: {"id": 1, "nome": "...", "email": "..."}
 * Resposta 401: {"erro": "E-mail ou senha incorretos."}
 */
require __DIR__ . '/config.php';

exigirMetodo('POST');
$dados = lerJson();

$email = strtolower(texto($dados, 'email'));
$senha = (string)($dados['senha'] ?? '');

if ($email === '' || $senha === '') {
    responderErro(400, 'Informe e-mail e senha.');
}

$pdo = conectar();
$busca = $pdo->prepare('SELECT id, nome, email, senha_hash FROM usuarios WHERE email = ?');
$busca->execute([$email]);
$usuario = $busca->fetch();

if (!$usuario || !password_verify($senha, $usuario['senha_hash'])) {
    responderErro(401, 'E-mail ou senha incorretos.');
}

responder(200, [
    'id' => (int)$usuario['id'],
    'nome' => $usuario['nome'],
    'email' => $usuario['email'],
]);
