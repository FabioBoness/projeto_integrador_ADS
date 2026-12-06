package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.Agencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgenciaRepository extends JpaRepository<Agencia, Long> {
    Optional<Agencia> findByCodigo(String codigo);
    boolean existsByCodigo(String codigo);
    boolean existsByCodigoAndIdNot(String codigo, Long id);
    List<Agencia> findAllByOrderByCodigoAsc();
    List<Agencia> findByAtivaTrueOrderByCodigoAsc();
    long countByAtivaTrue();
    long countByAtivaFalse();
}
