package com.unoesc.analisecredito.controller;

import com.unoesc.analisecredito.domain.enums.StatusProposta;
import com.unoesc.analisecredito.dto.*;
import com.unoesc.analisecredito.service.PropostaCreditoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST para CRUD de Propostas de Crédito, deliberação de status
 * e simulações financeiras (Tabela Price e Sistema SAC).
 */
@RestController
@RequestMapping("/api/propostas")
@Tag(name = "Propostas de Crédito", description = "CRUD de propostas com motor automático de análise de risco e simulador Price/SAC")
public class PropostaCreditoController {

    private final PropostaCreditoService propostaService;

    public PropostaCreditoController(PropostaCreditoService propostaService) {
        this.propostaService = propostaService;
    }

    @GetMapping
    @Operation(summary = "Listar propostas de crédito", description = "Lista propostas cadastradas com filtros opcionais por status ou cliente.")
    @ApiResponse(responseCode = "200", description = "Lista de propostas retornada com sucesso")
    public ResponseEntity<List<PropostaCreditoResponseDTO>> listar(
            @Parameter(description = "Filtrar por status da proposta")
            @RequestParam(required = false) StatusProposta status,
            @Parameter(description = "Filtrar pelo ID do cliente proponente")
            @RequestParam(required = false) Long clienteId) {
        return ResponseEntity.ok(propostaService.listarTodas(status, clienteId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar proposta por ID", description = "Retorna os detalhes da proposta e o diagnóstico completo do motor de crédito.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Proposta encontrada"),
        @ApiResponse(responseCode = "404", description = "Proposta não encontrada")
    })
    public ResponseEntity<PropostaCreditoResponseDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(propostaService.buscarPorId(id));
    }

    @PostMapping
    @Operation(
        summary = "Criar proposta de crédito",
        description = "Cadastra uma nova proposta de crédito e executa automaticamente a simulação financeira e o Motor de Decisão de Crédito."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Proposta criada e analisada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Erro de validação"),
        @ApiResponse(responseCode = "404", description = "Cliente ou linha de crédito não encontrados"),
        @ApiResponse(responseCode = "422", description = "Operação fora dos parâmetros da linha de crédito")
    })
    public ResponseEntity<PropostaCreditoResponseDTO> criar(@Valid @RequestBody PropostaCreditoRequestDTO request) {
        PropostaCreditoResponseDTO criada = propostaService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(criada.id())
            .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping("/{id}")
    @Operation(
        summary = "Atualizar proposta de crédito",
        description = "Atualiza os dados da proposta e recalcula automaticamente todos os indicadores de risco e amortização."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Proposta atualizada e recalculada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Erro de validação"),
        @ApiResponse(responseCode = "404", description = "Proposta, cliente ou linha não encontrados"),
        @ApiResponse(responseCode = "422", description = "Operação fora dos limites da linha")
    })
    public ResponseEntity<PropostaCreditoResponseDTO> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody PropostaCreditoRequestDTO request) {
        return ResponseEntity.ok(propostaService.atualizar(id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(
        summary = "Atualizar status da proposta",
        description = "Permite aprovar, aprovar com ressalva, reprovar ou cancelar uma proposta registrando o parecer do analista."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status atualizado com sucesso"),
        @ApiResponse(responseCode = "404", description = "Proposta não encontrada")
    })
    public ResponseEntity<PropostaCreditoResponseDTO> atualizarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarStatusPropostaDTO request) {
        return ResponseEntity.ok(propostaService.atualizarStatus(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir proposta de crédito", description = "Remove permanentemente uma proposta de crédito pelo ID.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Proposta excluída com sucesso"),
        @ApiResponse(responseCode = "404", description = "Proposta não encontrada")
    })
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        propostaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/cronograma")
    @Operation(
        summary = "Consultar cronograma de parcelas da proposta",
        description = "Gera o plano de amortização mês a mês (Price ou SAC) para uma proposta já cadastrada."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cronograma calculado com sucesso"),
        @ApiResponse(responseCode = "404", description = "Proposta não encontrada")
    })
    public ResponseEntity<SimulacaoFinanceiraResponseDTO> obterCronograma(@PathVariable Long id) {
        return ResponseEntity.ok(propostaService.obterCronogramaDaProposta(id));
    }

    @PostMapping("/simular")
    @Operation(
        summary = "Simular financiamento (Price / SAC)",
        description = "Executa uma simulação financeira avulsa sem persistir no banco de dados."
    )
    @ApiResponse(responseCode = "200", description = "Simulação calculada com sucesso")
    public ResponseEntity<SimulacaoFinanceiraResponseDTO> simular(
            @Valid @RequestBody SimulacaoFinanceiraRequestDTO request) {
        return ResponseEntity.ok(propostaService.simular(request));
    }
}
