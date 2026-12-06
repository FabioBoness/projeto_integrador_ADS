package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.PropostaCredito;
import com.unoesc.analisecredito.domain.enums.StatusProposta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório Spring Data JPA para operações de persistência de {@link PropostaCredito}.
 */
public interface PropostaCreditoRepository extends JpaRepository<PropostaCredito, Long> {

    @EntityGraph(attributePaths = {"cliente", "linhaCredito"})
    List<PropostaCredito> findAllByOrderByDataCadastroDesc();

    @EntityGraph(attributePaths = {"cliente", "linhaCredito"})
    Optional<PropostaCredito> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"cliente", "linhaCredito"})
    List<PropostaCredito> findByStatusOrderByDataCadastroDesc(StatusProposta status);

    @EntityGraph(attributePaths = {"cliente", "linhaCredito"})
    List<PropostaCredito> findByClienteIdOrderByDataCadastroDesc(Long clienteId);

    boolean existsByClienteId(Long clienteId);

    boolean existsByLinhaCreditoId(Long linhaCreditoId);
}
