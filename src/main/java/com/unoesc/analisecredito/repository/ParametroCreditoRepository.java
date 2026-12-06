package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.ParametroCredito;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParametroCreditoRepository extends JpaRepository<ParametroCredito, Long> {
    @EntityGraph(attributePaths = {"indexador", "linhaCredito"})
    Optional<ParametroCredito> findFirstByLinhaCreditoIdAndAtivoTrue(Long linhaCreditoId);

    @EntityGraph(attributePaths = {"indexador", "linhaCredito"})
    List<ParametroCredito> findByAtivoTrue();
}
