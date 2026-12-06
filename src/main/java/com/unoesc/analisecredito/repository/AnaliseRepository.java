package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.Analise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnaliseRepository extends JpaRepository<Analise, Long> {
    Optional<Analise> findByPropostaId(Long propostaId);
    void deleteByPropostaId(Long propostaId);
}
