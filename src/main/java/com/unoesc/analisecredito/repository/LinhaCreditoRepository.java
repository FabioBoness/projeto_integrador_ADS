package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.LinhaCredito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositório Spring Data JPA para operações de persistência de {@link LinhaCredito}.
 */
public interface LinhaCreditoRepository extends JpaRepository<LinhaCredito, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    List<LinhaCredito> findByAtivaTrueOrderByNomeAsc();

    List<LinhaCredito> findAllByOrderByNomeAsc();
}
