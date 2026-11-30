package com.biblioteca.repository;

import com.biblioteca.model.Autor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AutorRepository extends JpaRepository<Autor, Long> {

    // Carrega autores com seus livros em uma única consulta (evita N+1 ao contar livros).
    @Query("select distinct a from Autor a left join fetch a.livros order by a.nome")
    List<Autor> findAllComLivros();
}
