package com.biblioteca.repository;

import com.biblioteca.model.Livro;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LivroRepository extends JpaRepository<Livro, Long> {

    @EntityGraph(attributePaths = "autor")
    List<Livro> findAllByOrderByTituloAsc();

    @EntityGraph(attributePaths = "autor")
    List<Livro> findByTituloContainingIgnoreCaseOrderByTituloAsc(String titulo);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    boolean existsByAutorId(Long autorId);
}
