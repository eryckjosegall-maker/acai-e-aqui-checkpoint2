-- Banco de dados do app "Açaí é Aqui"
-- Como usar: abra o phpMyAdmin > aba "Importar" > escolha este arquivo > Executar.
-- (ou no terminal: mysql -u root -p < banco.sql)

DROP DATABASE IF EXISTS acai_e_aqui;
CREATE DATABASE acai_e_aqui CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE acai_e_aqui;

-- ---------- Cardápio (RF01 e RF02) ----------
CREATE TABLE produtos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(80) NOT NULL,
    descricao VARCHAR(255) NOT NULL,
    categoria ENUM('ACAI', 'COMBOS', 'BEBIDAS', 'EXTRAS') NOT NULL,
    emoji VARCHAR(16) NOT NULL,
    aceita_complementos TINYINT(1) NOT NULL DEFAULT 0,
    ativo TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE tamanhos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    produto_id INT NOT NULL,
    nome VARCHAR(30) NOT NULL,
    preco DECIMAL(8,2) NOT NULL,
    FOREIGN KEY (produto_id) REFERENCES produtos(id)
);

CREATE TABLE complementos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    preco DECIMAL(8,2) NOT NULL
);

-- ---------- Clientes ----------
CREATE TABLE usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL
);

-- ---------- Pedidos (RF04 e RF05) ----------
CREATE TABLE pedidos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    nome_cliente VARCHAR(100) NOT NULL,
    telefone VARCHAR(20) NOT NULL,
    rua VARCHAR(120) NOT NULL,
    numero VARCHAR(10) NOT NULL,
    bairro VARCHAR(80) NOT NULL,
    complemento VARCHAR(80) NOT NULL DEFAULT '',
    pagamento ENUM('PIX', 'CARTAO', 'DINHEIRO') NOT NULL,
    observacao VARCHAR(255) NOT NULL DEFAULT '',
    subtotal DECIMAL(8,2) NOT NULL,
    taxa_entrega DECIMAL(8,2) NOT NULL,
    total DECIMAL(8,2) NOT NULL,
    status ENUM('RECEBIDO', 'EM_PREPARO', 'SAIU_PARA_ENTREGA', 'ENTREGUE', 'CANCELADO') NOT NULL DEFAULT 'RECEBIDO',
    criado_em DATETIME NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) AUTO_INCREMENT = 1001;

CREATE TABLE pedido_itens (
    id INT AUTO_INCREMENT PRIMARY KEY,
    pedido_id INT NOT NULL,
    produto_id INT NOT NULL,
    tamanho_id INT NOT NULL,
    quantidade INT NOT NULL,
    preco_unitario DECIMAL(8,2) NOT NULL,
    FOREIGN KEY (pedido_id) REFERENCES pedidos(id),
    FOREIGN KEY (produto_id) REFERENCES produtos(id),
    FOREIGN KEY (tamanho_id) REFERENCES tamanhos(id)
);

CREATE TABLE pedido_item_complementos (
    pedido_item_id INT NOT NULL,
    complemento_id INT NOT NULL,
    PRIMARY KEY (pedido_item_id, complemento_id),
    FOREIGN KEY (pedido_item_id) REFERENCES pedido_itens(id),
    FOREIGN KEY (complemento_id) REFERENCES complementos(id)
);

-- ---------- Dados iniciais ----------
INSERT INTO produtos (id, nome, descricao, categoria, emoji, aceita_complementos) VALUES
(1, 'Açaí Tradicional', 'Açaí puro e cremoso, do jeitinho clássico.', 'ACAI', '🍇', 1),
(2, 'Açaí com Banana', 'Açaí batido com banana, mais docinho.', 'ACAI', '🍌', 1),
(3, 'Açaí com Morango', 'Açaí batido com morango, refrescante.', 'ACAI', '🍓', 1),
(4, 'Combo Casal', '2 açaís de 500ml com 3 complementos cada.', 'COMBOS', '💜', 1),
(5, 'Combo Família', '4 açaís de 500ml para dividir.', 'COMBOS', '👨‍👩‍👧', 1),
(6, 'Suco de Laranja', 'Natural, gelado, sem açúcar.', 'BEBIDAS', '🍊', 0),
(7, 'Água de Coco', 'Direto do coco, bem geladinha.', 'BEBIDAS', '🥥', 0),
(8, 'Complemento Extra', 'Pote avulso de complemento para levar.', 'EXTRAS', '🥣', 0);

INSERT INTO tamanhos (produto_id, nome, preco) VALUES
(1, '300ml', 14.00), (1, '500ml', 20.00), (1, '700ml', 27.00),
(2, '300ml', 14.00), (2, '500ml', 20.00), (2, '700ml', 27.00),
(3, '300ml', 14.00), (3, '500ml', 20.00), (3, '700ml', 27.00),
(4, 'Único', 36.00),
(5, 'Único', 68.00),
(6, '300ml', 7.00), (6, '500ml', 10.00),
(7, 'Unidade', 8.00),
(8, '100g', 6.00);

INSERT INTO complementos (id, nome, preco) VALUES
(1, 'Granola', 2.00),
(2, 'Leite em pó', 2.50),
(3, 'Banana', 2.00),
(4, 'Morango', 3.50),
(5, 'Leite condensado', 2.50),
(6, 'Paçoca', 3.00),
(7, 'Nutella', 5.00);

-- Conta de teste: demo@acai.com / 123456 (senha guardada como hash)
INSERT INTO usuarios (nome, email, senha_hash) VALUES
('Cliente Demo', 'demo@acai.com', '$2y$10$307qGF4tksIYjIr26HYL2OMonpj.QTWgRsOqDX8/rAcbMvi83aC3q');
