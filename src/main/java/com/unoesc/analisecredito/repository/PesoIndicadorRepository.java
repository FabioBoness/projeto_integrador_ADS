package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.PesoIndicador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PesoIndicadorRepository extends JpaRepository<PesoIndicador, Long> {
    List<PesoIndicador> findByParametroId(Long parametroId);
    Optional<PesoIndicador> findByParametroIdAndIndicador(Long parametroId, String indicador);
}
