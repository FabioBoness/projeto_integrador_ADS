package com.unoesc.analisecredito.controller;

import com.unoesc.analisecredito.domain.entity.TaxaMercado;
import com.unoesc.analisecredito.exception.ResourceNotFoundException;
import com.unoesc.analisecredito.repository.TaxaMercadoRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;

/**
 * Controlador REST CRUD para Taxas e Índices de Mercado (CDI, Selic, IPCA, TR, TJLP).
 */
@RestController
@RequestMapping("/api/taxas-mercado")
@Tag(name = "Taxas de Mercado", description = "Gerenciamento completo (CRUD) de taxas e indexadores de referência")
public class TaxaMercadoRestController {

    private final TaxaMercadoRepository taxaRepository;

    public TaxaMercadoRestController(TaxaMercadoRepository taxaRepository) {
        this.taxaRepository = taxaRepository;
    }

    public record TaxaDTO(
        Long id,
        @NotBlank String nome,
        String tipo,
        String fonte,
        @NotNull BigDecimal valorAtual,
        String periodicidade,
        LocalDate dataAtualizacao,
        Boolean ativo
    ) {
        static TaxaDTO from(TaxaMercado t) {
            return new TaxaDTO(t.getId(), t.getNome(), t.getTipo(), t.getFonte(), t.getValorAtual(), t.getPeriodicidade(), t.getDataAtualizacao(), t.getAtivo());
        }
    }

    @GetMapping
    @Operation(summary = "Listar taxas e índices de mercado")
    public ResponseEntity<List<TaxaDTO>> listar() {
        return ResponseEntity.ok(taxaRepository.findAllByOrderByNomeAsc().stream().map(TaxaDTO::from).toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar taxa por ID")
    public ResponseEntity<TaxaDTO> buscar(@PathVariable Long id) {
        TaxaMercado t = taxaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Taxa não encontrada: " + id));
        return ResponseEntity.ok(TaxaDTO.from(t));
    }

    @PostMapping
    @Operation(summary = "Cadastrar ou atualizar taxa de mercado")
    public ResponseEntity<TaxaDTO> criar(@Valid @RequestBody TaxaDTO dto) {
        TaxaMercado t = taxaRepository.findByNome(dto.nome().trim()).orElseGet(TaxaMercado::new);
        t.setNome(dto.nome().trim());
        t.setTipo(dto.tipo() != null && !dto.tipo().isBlank() ? dto.tipo() : "Taxa de Juros");
        t.setFonte(dto.fonte() != null && !dto.fonte().isBlank() ? dto.fonte() : "Banco Central do Brasil");
        t.setValorAtual(dto.valorAtual());
        t.setPeriodicidade(dto.periodicidade() != null && !dto.periodicidade().isBlank() ? dto.periodicidade() : "a.a.");
        t.setAtivo(dto.ativo() == null || dto.ativo());
        t = taxaRepository.save(t);
        URI loc = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(t.getId()).toUri();
        return ResponseEntity.created(loc).body(TaxaDTO.from(t));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar taxa de mercado")
    public ResponseEntity<TaxaDTO> atualizar(@PathVariable Long id, @Valid @RequestBody TaxaDTO dto) {
        TaxaMercado t = taxaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Taxa não encontrada: " + id));
        t.setNome(dto.nome().trim());
        if (dto.tipo() != null) t.setTipo(dto.tipo());
        if (dto.fonte() != null) t.setFonte(dto.fonte());
        t.setValorAtual(dto.valorAtual());
        if (dto.periodicidade() != null) t.setPeriodicidade(dto.periodicidade());
        if (dto.ativo() != null) t.setAtivo(dto.ativo());
        return ResponseEntity.ok(TaxaDTO.from(taxaRepository.save(t)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir taxa de mercado")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        TaxaMercado t = taxaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Taxa não encontrada: " + id));
        taxaRepository.delete(t);
        return ResponseEntity.noContent().build();
    }
}
