package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.DocumentoProposta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentoPropostaRepository extends JpaRepository<DocumentoProposta, Long> {
    List<DocumentoProposta> findByPropostaIdOrderByTipoDocumentoAsc(Long propostaId);
    Optional<DocumentoProposta> findFirstByPropostaIdAndTipoDocumentoIgnoreCase(Long propostaId, String tipoDocumento);
    boolean existsByPropostaId(Long propostaId);
    void deleteByPropostaId(Long propostaId);
}
