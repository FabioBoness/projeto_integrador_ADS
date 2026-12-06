package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório Spring Data JPA para operações de persistência de {@link Cliente}.
 */
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByCpfCnpj(String cpfCnpj);

    boolean existsByCpfCnpjAndIdNot(String cpfCnpj, Long id);

    Optional<Cliente> findByCpfCnpj(String cpfCnpj);

    List<Cliente> findByNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    List<Cliente> findAllByOrderByNomeAsc();
}
