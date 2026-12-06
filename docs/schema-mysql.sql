-- ============================================================================
-- Script DDL de referência para MySQL 8+
-- Sistema de Análise e Risco de Crédito (Java + Spring Boot + JPA)
-- Observação: o Hibernate (spring.jpa.hibernate.ddl-auto=update) cria e
-- atualiza automaticamente estas tabelas ao iniciar a aplicação.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS analise_credito
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE analise_credito;

CREATE TABLE IF NOT EXISTS clientes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    cpf_cnpj VARCHAR(18) NOT NULL UNIQUE,
    tipo_pessoa VARCHAR(2) NOT NULL,
    email VARCHAR(120),
    telefone VARCHAR(30),
    renda_mensal DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    despesa_mensal DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    score INT NOT NULL DEFAULT 600,
    endividamento_atual DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    patrimonio_total DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tempo_atividade_meses INT NOT NULL DEFAULT 24,
    inadimplencia_interna BOOLEAN NOT NULL DEFAULT FALSE,
    inadimplencia_mercado BOOLEAN NOT NULL DEFAULT FALSE,
    data_cadastro DATETIME NOT NULL,
    data_atualizacao DATETIME NOT NULL,
    INDEX idx_clientes_nome (nome),
    INDEX idx_clientes_cpf_cnpj (cpf_cnpj)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS linhas_credito (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL UNIQUE,
    categoria VARCHAR(50) NOT NULL,
    descricao TEXT,
    taxa_juros_minima DECIMAL(7, 4) NOT NULL,
    taxa_juros_maxima DECIMAL(7, 4) NOT NULL,
    prazo_minimo_meses INT NOT NULL,
    prazo_maximo_meses INT NOT NULL,
    valor_minimo_operacao DECIMAL(15, 2) NOT NULL,
    valor_maximo_operacao DECIMAL(15, 2) NOT NULL,
    score_minimo INT NOT NULL,
    endividamento_maximo_percentual DECIMAL(5, 2) NOT NULL,
    sistema_amortizacao_padrao VARCHAR(10) NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    data_cadastro DATETIME NOT NULL,
    data_atualizacao DATETIME NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS propostas_credito (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero_proposta VARCHAR(40) NOT NULL UNIQUE,
    cliente_id BIGINT NOT NULL,
    linha_credito_id BIGINT NOT NULL,
    valor_solicitado DECIMAL(15, 2) NOT NULL,
    taxa_juros_mensal DECIMAL(7, 4) NOT NULL,
    prazo_meses INT NOT NULL,
    sistema_amortizacao VARCHAR(10) NOT NULL,
    valor_garantia DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    tipo_garantia VARCHAR(80),
    finalidade VARCHAR(200),
    observacoes TEXT,
    prestacao_inicial DECIMAL(15, 2),
    total_juros DECIMAL(15, 2),
    valor_total_operacao DECIMAL(15, 2),
    capacidade_pagamento DECIMAL(15, 2),
    endividamento_projetado DECIMAL(7, 2),
    perda_esperada_estimada DECIMAL(15, 2),
    pontuacao_final DECIMAL(6, 2),
    classificacao_risco VARCHAR(5),
    recomendacao_motor VARCHAR(30),
    status VARCHAR(30) NOT NULL,
    parecer_tecnico TEXT,
    data_cadastro DATETIME NOT NULL,
    data_atualizacao DATETIME NOT NULL,
    INDEX idx_propostas_numero (numero_proposta),
    INDEX idx_propostas_status (status),
    INDEX idx_propostas_cliente (cliente_id),
    CONSTRAINT fk_proposta_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id),
    CONSTRAINT fk_proposta_linha FOREIGN KEY (linha_credito_id) REFERENCES linhas_credito(id)
) ENGINE=InnoDB;
