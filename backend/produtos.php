<?php
/**
 * GET /produtos.php  (RF01)
 * Devolve o cardápio completo: cada produto com seus tamanhos e,
 * se aceitar, a lista de complementos disponíveis.
 */
require __DIR__ . '/config.php';

exigirMetodo('GET');
$pdo = conectar();

$produtos = $pdo->query(
    'SELECT id, nome, descricao, categoria, emoji, aceita_complementos
       FROM produtos
      WHERE ativo = 1
      ORDER BY id'
)->fetchAll();

$tamanhos = $pdo->query('SELECT id, produto_id, nome, preco FROM tamanhos ORDER BY preco')->fetchAll();
$complementos = $pdo->query('SELECT id, nome, preco FROM complementos ORDER BY id')->fetchAll();

// Converte os números (o PDO devolve tudo como texto no MySQL)
$complementos = array_map(fn($c) => [
    'id' => (int)$c['id'],
    'nome' => $c['nome'],
    'preco' => (float)$c['preco'],
], $complementos);

// Agrupa os tamanhos por produto
$tamanhosPorProduto = [];
foreach ($tamanhos as $t) {
    $tamanhosPorProduto[(int)$t['produto_id']][] = [
        'id' => (int)$t['id'],
        'nome' => $t['nome'],
        'preco' => (float)$t['preco'],
    ];
}

$resposta = [];
foreach ($produtos as $p) {
    $id = (int)$p['id'];
    $resposta[] = [
        'id' => $id,
        'nome' => $p['nome'],
        'descricao' => $p['descricao'],
        'categoria' => $p['categoria'],
        'emoji' => $p['emoji'],
        'tamanhos' => $tamanhosPorProduto[$id] ?? [],
        'complementos' => $p['aceita_complementos'] ? $complementos : [],
    ];
}

responder(200, $resposta);
