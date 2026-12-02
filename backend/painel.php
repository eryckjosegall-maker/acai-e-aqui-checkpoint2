<?php
/**
 * Painel da loja (uso no computador, pelo navegador): http://localhost/acai-api/painel.php
 * Lista os pedidos mais recentes e permite avançar o status ou cancelar.
 * O app do cliente vê a mudança na próxima consulta (a cada 5 s) e mostra uma notificação.
 *
 * Painel simples para a demonstração: não tem login, então use só na rede local.
 */
require __DIR__ . '/config.php';
header('Content-Type: text/html; charset=utf-8');

const FLUXO = ['RECEBIDO', 'EM_PREPARO', 'SAIU_PARA_ENTREGA', 'ENTREGUE'];
const ROTULOS = [
    'RECEBIDO' => 'Recebido',
    'EM_PREPARO' => 'Em preparo',
    'SAIU_PARA_ENTREGA' => 'Saiu para entrega',
    'ENTREGUE' => 'Entregue',
    'CANCELADO' => 'Cancelado',
];

$pdo = conectar();

// ---- Ações dos botões ----
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $id = (int)($_POST['id'] ?? 0);
    $acao = $_POST['acao'] ?? '';
    $busca = $pdo->prepare('SELECT status FROM pedidos WHERE id = ?');
    $busca->execute([$id]);
    $status = $busca->fetchColumn();

    $novo = null;
    $posicao = array_search($status, FLUXO, true);
    if ($acao === 'avancar' && $posicao !== false && $posicao < count(FLUXO) - 1) {
        $novo = FLUXO[$posicao + 1];
    } elseif ($acao === 'cancelar' && $status !== 'ENTREGUE' && $status !== 'CANCELADO') {
        $novo = 'CANCELADO';
    }
    if ($novo) {
        $pdo->prepare('UPDATE pedidos SET status = ? WHERE id = ?')->execute([$novo, $id]);
    }
    header('Location: painel.php');   // evita reenviar o formulário ao atualizar a página
    exit;
}

$pedidos = $pdo->query(
    'SELECT id, nome_cliente, bairro, total, status, criado_em
       FROM pedidos ORDER BY id DESC LIMIT 30'
)->fetchAll();

$e = fn($t) => htmlspecialchars((string)$t, ENT_QUOTES, 'UTF-8');
?>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta http-equiv="refresh" content="10">
<title>Painel da loja · Açaí é Aqui</title>
<style>
  body { font-family: system-ui, sans-serif; margin: 32px; color: #222; }
  h1 { color: #5B2A86; margin-bottom: 4px; }
  p.dica { color: #666; margin-top: 0; }
  table { border-collapse: collapse; width: 100%; max-width: 980px; }
  th, td { padding: 10px 12px; border-bottom: 1px solid #e3e3e3; text-align: left; }
  th { background: #f4effa; }
  .st { padding: 3px 10px; border-radius: 12px; font-size: 13px; background: #eee; }
  .RECEBIDO { background: #fff4d6; } .EM_PREPARO { background: #e8dcf5; }
  .SAIU_PARA_ENTREGA { background: #dcecff; } .ENTREGUE { background: #dff5e1; }
  .CANCELADO { background: #fde0e0; }
  button { padding: 6px 12px; border-radius: 6px; border: 1px solid #5B2A86; cursor: pointer; }
  button.principal { background: #5B2A86; color: #fff; }
  button.cancelar { background: #fff; color: #b00020; border-color: #b00020; }
  form { display: inline; }
</style>
</head>
<body>
<h1>Painel da loja</h1>
<p class="dica">Atualiza sozinho a cada 10 segundos.</p>

<?php if (!$pedidos): ?>
  <p>Nenhum pedido ainda.</p>
<?php else: ?>
<table>
  <tr><th>Pedido</th><th>Cliente</th><th>Bairro</th><th>Total</th><th>Feito em</th><th>Status</th><th>Ações</th></tr>
  <?php foreach ($pedidos as $p):
      $pos = array_search($p['status'], FLUXO, true);
      $podeAvancar = $pos !== false && $pos < count(FLUXO) - 1;
      $podeCancelar = !in_array($p['status'], ['ENTREGUE', 'CANCELADO'], true);
  ?>
  <tr>
    <td>#<?= $e($p['id']) ?></td>
    <td><?= $e($p['nome_cliente']) ?></td>
    <td><?= $e($p['bairro']) ?></td>
    <td>R$ <?= number_format((float)$p['total'], 2, ',', '.') ?></td>
    <td><?= $e(date('d/m H:i', strtotime($p['criado_em']))) ?></td>
    <td><span class="st <?= $e($p['status']) ?>"><?= $e(ROTULOS[$p['status']] ?? $p['status']) ?></span></td>
    <td>
      <?php if ($podeAvancar): ?>
        <form method="post"><input type="hidden" name="id" value="<?= $e($p['id']) ?>">
          <button class="principal" name="acao" value="avancar">→ <?= $e(ROTULOS[FLUXO[$pos + 1]]) ?></button></form>
      <?php endif; ?>
      <?php if ($podeCancelar): ?>
        <form method="post"><input type="hidden" name="id" value="<?= $e($p['id']) ?>">
          <button class="cancelar" name="acao" value="cancelar">Cancelar</button></form>
      <?php endif; ?>
    </td>
  </tr>
  <?php endforeach; ?>
</table>
<?php endif; ?>
</body>
</html>
