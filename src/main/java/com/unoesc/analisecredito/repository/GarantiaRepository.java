package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.Garantia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GarantiaRepository extends JpaRepository<Garantia, Long> {
    List<Garantia> findByOperacaoId(Long operacaoId);
}
