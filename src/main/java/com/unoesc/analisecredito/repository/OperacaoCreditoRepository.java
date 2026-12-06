package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.OperacaoCredito;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OperacaoCreditoRepository extends JpaRepository<OperacaoCredito, Long> {
    boolean existsByNumeroContrato(String numeroContrato);
}
