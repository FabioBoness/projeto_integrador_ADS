package com.unoesc.analisecredito.controller;

import com.unoesc.analisecredito.domain.entity.Agencia;
import com.unoesc.analisecredito.exception.BusinessRuleException;
import com.unoesc.analisecredito.exception.ResourceNotFoundException;
import com.unoesc.analisecredito.repository.AgenciaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST CRUD para Agências da instituição financeira (documentado no Swagger).
 */
@RestController
@RequestMapping("/api/agencias")
@Tag(name = "Agências", description = "Gerenciamento completo (CRUD) de agências da instituição financeira")
public class AgenciaRestController {

    private final AgenciaRepository agenciaRepository;

    public AgenciaRestController(AgenciaRepository agenciaRepository) {
        this.agenciaRepository = agenciaRepository;
    }

    public record AgenciaDTO(
        Long id,
        @NotBlank(message = "Código é obrigatório") String codigo,
        @NotBlank(message = "Nome é obrigatório") String nome,
        String cidade,
        String uf,
        Boolean ativa
    ) {
        static AgenciaDTO from(Agencia a) {
            return new AgenciaDTO(a.getId(), a.getCodigo(), a.getNome(), a.getCidade(), a.getUf(), a.getAtiva());
        }
    }

    @GetMapping
    @Operation(summary = "Listar agências")
    public ResponseEntity<List<AgenciaDTO>> listar() {
        return ResponseEntity.ok(agenciaRepository.findAllByOrderByCodigoAsc().stream().map(AgenciaDTO::from).toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar agência por ID")
    public ResponseEntity<AgenciaDTO> buscar(@PathVariable Long id) {
        Agencia a = agenciaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Agência não encontrada: " + id));
        return ResponseEntity.ok(AgenciaDTO.from(a));
    }

    @PostMapping
    @Operation(summary = "Cadastrar agência")
    public ResponseEntity<AgenciaDTO> criar(@Valid @RequestBody AgenciaDTO dto) {
        if (agenciaRepository.existsByCodigo(dto.codigo().trim())) {
            throw new BusinessRuleException("Já existe uma agência com o código: " + dto.codigo());
        }
        Agencia a = new Agencia(dto.codigo().trim(), dto.nome().trim(), dto.cidade(), dto.uf());
        a.setAtiva(dto.ativa() == null || dto.ativa());
        a = agenciaRepository.save(a);
        URI loc = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(a.getId()).toUri();
        return ResponseEntity.created(loc).body(AgenciaDTO.from(a));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar agência")
    public ResponseEntity<AgenciaDTO> atualizar(@PathVariable Long id, @Valid @RequestBody AgenciaDTO dto) {
        Agencia a = agenciaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Agência não encontrada: " + id));
        if (agenciaRepository.existsByCodigoAndIdNot(dto.codigo().trim(), id)) {
            throw new BusinessRuleException("Código já utilizado por outra agência: " + dto.codigo());
        }
        a.setCodigo(dto.codigo().trim());
        a.setNome(dto.nome().trim());
        a.setCidade(dto.cidade());
        a.setUf(dto.uf());
        if (dto.ativa() != null) a.setAtiva(dto.ativa());
        return ResponseEntity.ok(AgenciaDTO.from(agenciaRepository.save(a)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir agência")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        Agencia a = agenciaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Agência não encontrada: " + id));
        agenciaRepository.delete(a);
        return ResponseEntity.noContent().build();
    }
}
