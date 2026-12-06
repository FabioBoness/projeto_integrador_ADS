package com.unoesc.analisecredito.repository;

import com.unoesc.analisecredito.domain.entity.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    @EntityGraph(attributePaths = {"agencias"})
    Optional<Usuario> findByUsername(String username);

    @EntityGraph(attributePaths = {"agencias"})
    Optional<Usuario> findWithAgenciasById(Long id);

    boolean existsByUsername(String username);

    @EntityGraph(attributePaths = {"agencias"})
    List<Usuario> findAllByOrderByFirstNameAscUsernameAsc();

    long countByActiveTrue();
    long countByActiveFalse();
}
