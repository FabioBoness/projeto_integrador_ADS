package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.RegraAlcada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegraAlcadaRepository extends JpaRepository<RegraAlcada, Long> {
    List<RegraAlcada> findByLinhaCreditoIdOrderByNiveisExigidosAscValorMinimoAsc(Long linhaCreditoId);
    List<RegraAlcada> findByLinhaCreditoIdAndAtivoTrueOrderByNiveisExigidosAscValorMinimoAsc(Long linhaCreditoId);
}
