package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.TipoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoDocumentoRepository extends JpaRepository<TipoDocumento, Long> {
    boolean existsByNomeIgnoreCase(String nome);
    List<TipoDocumento> findByAtivoTrueOrderByNomeAsc();
}
