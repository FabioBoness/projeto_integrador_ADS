package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.TaxaMercado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaxaMercadoRepository extends JpaRepository<TaxaMercado, Long> {
    Optional<TaxaMercado> findByNome(String nome);
    List<TaxaMercado> findAllByOrderByNomeAsc();
}
