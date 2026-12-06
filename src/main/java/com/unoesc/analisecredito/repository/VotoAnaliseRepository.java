package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.VotoAnalise;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VotoAnaliseRepository extends JpaRepository<VotoAnalise, Long> {
    @EntityGraph(attributePaths = {"usuario"})
    List<VotoAnalise> findByPropostaIdOrderByNivelVotacaoAscDataVotoAsc(Long propostaId);

    boolean existsByPropostaId(Long propostaId);

    boolean existsByPropostaIdAndNivelVotacaoAndUsuarioId(Long propostaId, Integer nivelVotacao, Long usuarioId);

    boolean existsByPropostaIdAndUsuarioId(Long propostaId, Long usuarioId);

    void deleteByPropostaId(Long propostaId);
}
