<?php
/**
 * POST /pedidos.php        (RF04) registra um pedido
 * GET  /pedidos.php?id=N   (RF05) consulta o status de um pedido
 *
 * O preço é sempre recalculado aqui, com os valores do banco:
 * o app envia só os IDs (produto, tamanho, complementos) e a quantidade.
 */
require __DIR__ . '/config.php';

const ETAPAS = ['RECEBIDO', 'EM_PREPARO', 'SAIU_PARA_ENTREGA', 'ENTREGUE'];
const PAGAMENTOS = ['PIX', 'CARTAO', 'DINHEIRO'];

$pdo = conectar();

switch ($_SERVER['REQUEST_METHOD']) {
    case 'POST':
        criarPedido($pdo, lerJson());
        break;
    case 'GET':
        consultarPedido($pdo, (int)($_GET['id'] ?? 0));
        break;
    default:
        responderErro(405, 'Use GET ou POST neste endpoint.');
}

function criarPedido(PDO $pdo, array $dados): void
{
    // ---- Validação dos dados de entrega ----
    $usuarioId = (int)($dados['usuario_id'] ?? 0);
    $obrigatorios = ['nome', 'telefone', 'rua', 'numero', 'bairro'];
    foreach ($obrigatorios as $campo) {
        if (texto($dados, $campo) === '') {
            responderErro(400, "O campo '$campo' é obrigatório.");
        }
    }
    $pagamento = texto($dados, 'pagamento');
    if (!in_array($pagamento, PAGAMENTOS, true)) {
        responderErro(400, 'Forma de pagamento inválida.');
    }
    $itens = $dados['itens'] ?? [];
    if (!is_array($itens) || count($itens) === 0) {
        responderErro(400, 'O pedido precisa ter ao menos um item.');
    }

    $usuario = $pdo->prepare('SELECT id FROM usuarios WHERE id = ?');
    $usuario->execute([$usuarioId]);
    if (!$usuario->fetch()) {
        responderErro(400, 'Usuário não encontrado. Faça login novamente.');
    }

    // ---- Confere cada item e calcula o preço com os valores do banco ----
    $buscaTamanho = $pdo->prepare(
        'SELECT t.preco, p.aceita_complementos
           FROM tamanhos t JOIN produtos p ON p.id = t.produto_id
          WHERE t.id = ? AND t.produto_id = ? AND p.ativo = 1'
    );
    $buscaComplemento = $pdo->prepare('SELECT preco FROM complementos WHERE id = ?');

    $itensConferidos = [];
    $subtotal = 0.0;
    foreach ($itens as $item) {
        $produtoId = (int)($item['produto_id'] ?? 0);
        $tamanhoId = (int)($item['tamanho_id'] ?? 0);
        $quantidade = (int)($item['quantidade'] ?? 0);
        $complementos = array_map('intval', (array)($item['complementos'] ?? []));

        if ($quantidade < 1) responderErro(400, 'Quantidade inválida.');

        $buscaTamanho->execute([$tamanhoId, $produtoId]);
        $tamanho = $buscaTamanho->fetch();
        if (!$tamanho) responderErro(400, "Produto $produtoId com tamanho $tamanhoId não existe.");
        if ($complementos && !$tamanho['aceita_complementos']) {
            responderErro(400, "O produto $produtoId não aceita complementos.");
        }

        $precoUnitario = (float)$tamanho['preco'];
        foreach ($complementos as $complementoId) {
            $buscaComplemento->execute([$complementoId]);
            $complemento = $buscaComplemento->fetch();
            if (!$complemento) responderErro(400, "Complemento $complementoId não existe.");
            $precoUnitario += (float)$complemento['preco'];
        }

        $subtotal += $precoUnitario * $quantidade;
        $itensConferidos[] = compact('produtoId', 'tamanhoId', 'quantidade', 'complementos', 'precoUnitario');
    }

    // ---- Grava tudo numa transação: ou salva o pedido inteiro, ou nada ----
    $pdo->beginTransaction();
    try {
        $insere = $pdo->prepare(
            'INSERT INTO pedidos (usuario_id, nome_cliente, telefone, rua, numero, bairro, complemento,
                                  pagamento, observacao, subtotal, taxa_entrega, total, status, criado_em)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)'
        );
        $insere->execute([
            $usuarioId,
            texto($dados, 'nome'),
            texto($dados, 'telefone'),
            texto($dados, 'rua'),
            texto($dados, 'numero'),
            texto($dados, 'bairro'),
            texto($dados, 'complemento'),
            $pagamento,
            texto($dados, 'observacao'),
            $subtotal,
            TAXA_ENTREGA,
            $subtotal + TAXA_ENTREGA,
            ETAPAS[0],
            date('Y-m-d H:i:s'),
        ]);
        $pedidoId = (int)$pdo->lastInsertId();

        $insereItem = $pdo->prepare(
            'INSERT INTO pedido_itens (pedido_id, produto_id, tamanho_id, quantidade, preco_unitario)
             VALUES (?, ?, ?, ?, ?)'
        );
        $insereComplemento = $pdo->prepare(
            'INSERT INTO pedido_item_complementos (pedido_item_id, complemento_id) VALUES (?, ?)'
        );
        foreach ($itensConferidos as $item) {
            $insereItem->execute([$pedidoId, $item['produtoId'], $item['tamanhoId'],
                                  $item['quantidade'], $item['precoUnitario']]);
            $itemId = (int)$pdo->lastInsertId();
            foreach ($item['complementos'] as $complementoId) {
                $insereComplemento->execute([$itemId, $complementoId]);
            }
        }
        $pdo->commit();
    } catch (Throwable $e) {
        $pdo->rollBack();
        responderErro(500, 'Erro ao salvar o pedido.');
    }

    responder(201, buscarPedido($pdo, $pedidoId));
}

function consultarPedido(PDO $pdo, int $id): void
{
    if ($id <= 0) responderErro(400, 'Informe o id do pedido: pedidos.php?id=1001');

    $pedido = buscarPedido($pdo, $id);
    if (!$pedido) responderErro(404, 'Pedido não encontrado.');

    if (AVANCO_AUTOMATICO) {
        $pedido = avancarStatus($pdo, $pedido);
    }
    responder(200, $pedido);
}

function buscarPedido(PDO $pdo, int $id): ?array
{
    $busca = $pdo->prepare(
        'SELECT id, status, subtotal, taxa_entrega, total, criado_em FROM pedidos WHERE id = ?'
    );
    $busca->execute([$id]);
    $linha = $busca->fetch();
    if (!$linha) return null;

    return [
        'id' => (int)$linha['id'],
        'status' => $linha['status'],
        'subtotal' => (float)$linha['subtotal'],
        'taxa_entrega' => (float)$linha['taxa_entrega'],
        'total' => (float)$linha['total'],
        'criado_em' => $linha['criado_em'],
    ];
}

/** Simulação da cozinha: calcula a etapa pelo tempo desde a criação e salva no banco. */
function avancarStatus(PDO $pdo, array $pedido): array
{
    $segundos = time() - strtotime($pedido['criado_em']);
    $etapaPeloTempo = min(intdiv(max($segundos, 0), SEGUNDOS_POR_ETAPA), count(ETAPAS) - 1);
    $etapaAtual = (int)array_search($pedido['status'], ETAPAS, true);

    if ($etapaPeloTempo > $etapaAtual) {
        $pedido['status'] = ETAPAS[$etapaPeloTempo];
        $pdo->prepare('UPDATE pedidos SET status = ? WHERE id = ?')
            ->execute([$pedido['status'], $pedido['id']]);
    }
    return $pedido;
}
