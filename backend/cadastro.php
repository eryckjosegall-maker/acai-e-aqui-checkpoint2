<?php
/**
 * POST /cadastro.php
 * Corpo: {"nome": "...", "email": "...", "senha": "..."}
 * Resposta 201: {"id": 1, "nome": "...", "email": "..."}
 */
require __DIR__ . '/config.php';

exigirMetodo('POST');
$dados = lerJson();

$nome = texto($dados, 'nome');
$email = strtolower(texto($dados, 'email'));
$senha = (string)($dados['senha'] ?? '');

if ($nome === '') responderErro(400, 'Informe o nome.');
if (!filter_var($email, FILTER_VALIDATE_EMAIL)) responderErro(400, 'E-mail inválido.');
if (strlen($senha) < 6) responderErro(400, 'A senha deve ter ao menos 6 caracteres.');

$pdo = conectar();

$busca = $pdo->prepare('SELECT id FROM usuarios WHERE email = ?');
$busca->execute([$email]);
if ($busca->fetch()) {
    responderErro(409, 'Esse e-mail já está cadastrado.');
}

// A senha nunca é guardada em texto puro: salvamos só o hash
$insere = $pdo->prepare('INSERT INTO usuarios (nome, email, senha_hash) VALUES (?, ?, ?)');
$insere->execute([$nome, $email, password_hash($senha, PASSWORD_DEFAULT)]);

responder(201, [
    'id' => (int)$pdo->lastInsertId(),
    'nome' => $nome,
    'email' => $email,
]);
