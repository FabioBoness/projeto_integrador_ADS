package com.unoesc.analisecredito.config;

import com.unoesc.analisecredito.domain.enums.SistemaAmortizacao;
import com.unoesc.analisecredito.domain.enums.TipoPessoa;
import com.unoesc.analisecredito.dto.ClienteRequestDTO;
import com.unoesc.analisecredito.dto.ClienteResponseDTO;
import com.unoesc.analisecredito.dto.LinhaCreditoRequestDTO;
import com.unoesc.analisecredito.dto.LinhaCreditoResponseDTO;
import com.unoesc.analisecredito.dto.PropostaCreditoRequestDTO;
import com.unoesc.analisecredito.repository.ClienteRepository;
import com.unoesc.analisecredito.repository.LinhaCreditoRepository;
import com.unoesc.analisecredito.service.ClienteService;
import com.unoesc.analisecredito.service.LinhaCreditoService;
import com.unoesc.analisecredito.service.PropostaCreditoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Popula o banco de dados com registros iniciais de demonstração caso ainda
 * esteja vazio, facilitando o teste imediato dos endpoints no Swagger UI.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final ClienteRepository clienteRepository;
    private final LinhaCreditoRepository linhaCreditoRepository;
    private final ClienteService clienteService;
    private final LinhaCreditoService linhaCreditoService;
    private final PropostaCreditoService propostaCreditoService;

    public DataInitializer(
            ClienteRepository clienteRepository,
            LinhaCreditoRepository linhaCreditoRepository,
            ClienteService clienteService,
            LinhaCreditoService linhaCreditoService,
            PropostaCreditoService propostaCreditoService) {
        this.clienteRepository = clienteRepository;
        this.linhaCreditoRepository = linhaCreditoRepository;
        this.clienteService = clienteService;
        this.linhaCreditoService = linhaCreditoService;
        this.propostaCreditoService = propostaCreditoService;
    }

    @Override
    public void run(String... args) {
        if (clienteRepository.count() > 0 || linhaCreditoRepository.count() > 0) {
            return;
        }

        log.info("Populando dados iniciais de demonstração no banco de dados...");

        LinhaCreditoResponseDTO capitalGiro = linhaCreditoService.criar(new LinhaCreditoRequestDTO(
            "Capital de Giro Empresarial",
            "Empresarial",
            "Crédito para reforço de fluxo de caixa, reposição de estoques e expansão comercial.",
            new BigDecimal("1.45"),
            new BigDecimal("3.80"),
            6,
            60,
            new BigDecimal("5000.00"),
            new BigDecimal("500000.00"),
            550,
            new BigDecimal("35.00"),
            SistemaAmortizacao.PRICE,
            true
        ));

        LinhaCreditoResponseDTO financiamentoEquipamentos = linhaCreditoService.criar(new LinhaCreditoRequestDTO(
            "Financiamento de Máquinas e Equipamentos",
            "Investimento",
            "Linha destinada à aquisição de maquinário industrial e modernização tecnológica.",
            new BigDecimal("1.15"),
            new BigDecimal("2.90"),
            12,
            84,
            new BigDecimal("10000.00"),
            new BigDecimal("1500000.00"),
            600,
            new BigDecimal("40.00"),
            SistemaAmortizacao.SAC,
            true
        ));

        ClienteResponseDTO clientePj = clienteService.criar(new ClienteRequestDTO(
            "Metalúrgica Oeste Ltda",
            "12.345.678/0001-90",
            TipoPessoa.PJ,
            "financeiro@metalurgicaoeste.com.br",
            "(49) 3555-1200",
            new BigDecimal("65000.00"),
            new BigDecimal("28000.00"),
            820,
            new BigDecimal("4500.00"),
            new BigDecimal("950000.00"),
            72,
            false,
            false
        ));

        ClienteResponseDTO clientePf = clienteService.criar(new ClienteRequestDTO(
            "Mariana Fernandes",
            "123.456.789-01",
            TipoPessoa.PF,
            "mariana.fernandes@email.com",
            "(49) 99911-2233",
            new BigDecimal("12500.00"),
            new BigDecimal("4800.00"),
            710,
            new BigDecimal("1100.00"),
            new BigDecimal("280000.00"),
            36,
            false,
            false
        ));

        propostaCreditoService.criar(new PropostaCreditoRequestDTO(
            clientePj.id(),
            financiamentoEquipamentos.id(),
            new BigDecimal("180000.00"),
            new BigDecimal("1.55"),
            48,
            SistemaAmortizacao.SAC,
            new BigDecimal("240000.00"),
            "Alienação Fiduciária",
            "Aquisição de torno CNC industrial",
            "Proposta inicial de demonstração com excelente cobertura de garantia."
        ));

        propostaCreditoService.criar(new PropostaCreditoRequestDTO(
            clientePf.id(),
            capitalGiro.id(),
            new BigDecimal("35000.00"),
            new BigDecimal("1.95"),
            24,
            SistemaAmortizacao.PRICE,
            new BigDecimal("40000.00"),
            "Aval / Fiança",
            "Ampliação de consultório odontológico",
            "Proposta inicial de demonstração para Pessoa Física."
        ));

        log.info("Dados iniciais de demonstração criados com sucesso.");
    }
}
