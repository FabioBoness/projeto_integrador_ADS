package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.RegraDocumentacaoLinha;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegraDocumentacaoLinhaRepository extends JpaRepository<RegraDocumentacaoLinha, Long> {
    @EntityGraph(attributePaths = {"tipoDocumento"})
    List<RegraDocumentacaoLinha> findByLinhaCreditoIdOrderByObrigatoriedadeAscTipoDocumentoNomeAsc(Long linhaCreditoId);

    Optional<RegraDocumentacaoLinha> findByLinhaCreditoIdAndTipoDocumentoId(Long linhaCreditoId, Long tipoDocumentoId);

    @EntityGraph(attributePaths = {"tipoDocumento"})
    Optional<RegraDocumentacaoLinha> findFirstByLinhaCreditoIdAndTipoDocumentoNomeIgnoreCase(Long linhaCreditoId, String nome);

    void deleteByLinhaCreditoIdAndTipoDocumentoId(Long linhaCreditoId, Long tipoDocumentoId);

    void deleteByTipoDocumentoId(Long tipoDocumentoId);
}
