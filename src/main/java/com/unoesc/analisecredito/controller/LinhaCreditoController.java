package com.unoesc.analisecredito.controller;

import com.unoesc.analisecredito.dto.LinhaCreditoRequestDTO;
import com.unoesc.analisecredito.dto.LinhaCreditoResponseDTO;
import com.unoesc.analisecredito.service.LinhaCreditoService;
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
 * Controlador REST para operações de CRUD de Linhas de Crédito e seus parâmetros.
 */
@RestController
@RequestMapping("/api/linhas-credito")
@Tag(name = "Linhas de Crédito", description = "Gerenciamento completo (CRUD) das linhas de crédito e parâmetros de risco")
public class LinhaCreditoController {

    private final LinhaCreditoService linhaCreditoService;

    public LinhaCreditoController(LinhaCreditoService linhaCreditoService) {
        this.linhaCreditoService = linhaCreditoService;
    }

    @GetMapping
    @Operation(summary = "Listar linhas de crédito", description = "Lista todas as linhas de crédito cadastradas, podendo filtrar apenas as ativas.")
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    public ResponseEntity<List<LinhaCreditoResponseDTO>> listar(
            @Parameter(description = "Quando true, retorna apenas linhas ativas")
            @RequestParam(required = false) Boolean apenasAtivas) {
        return ResponseEntity.ok(linhaCreditoService.listarTodas(apenasAtivas));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar linha de crédito por ID", description = "Retorna os parâmetros completos de uma linha de crédito.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Linha de crédito encontrada"),
        @ApiResponse(responseCode = "404", description = "Linha de crédito não encontrada")
    })
    public ResponseEntity<LinhaCreditoResponseDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(linhaCreditoService.buscarPorId(id));
    }

    @PostMapping
    @Operation(summary = "Cadastrar linha de crédito", description = "Cria uma nova linha de crédito com seus limites de taxa, prazo, valor e score.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Linha de crédito criada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Erro de validação nos dados informados"),
        @ApiResponse(responseCode = "422", description = "Nome duplicado ou limites inconsistentes")
    })
    public ResponseEntity<LinhaCreditoResponseDTO> criar(@Valid @RequestBody LinhaCreditoRequestDTO request) {
        LinhaCreditoResponseDTO criada = linhaCreditoService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(criada.id())
            .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar linha de crédito", description = "Atualiza os parâmetros de uma linha de crédito existente.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Linha de crédito atualizada"),
        @ApiResponse(responseCode = "400", description = "Erro de validação"),
        @ApiResponse(responseCode = "404", description = "Linha de crédito não encontrada"),
        @ApiResponse(responseCode = "422", description = "Conflito de nome ou limites inválidos")
    })
    public ResponseEntity<LinhaCreditoResponseDTO> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody LinhaCreditoRequestDTO request) {
        return ResponseEntity.ok(linhaCreditoService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir linha de crédito", description = "Exclui uma linha de crédito pelo ID caso não haja propostas vinculadas.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Linha de crédito excluída"),
        @ApiResponse(responseCode = "404", description = "Linha de crédito não encontrada"),
        @ApiResponse(responseCode = "422", description = "Linha possui propostas vinculadas")
    })
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        linhaCreditoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
