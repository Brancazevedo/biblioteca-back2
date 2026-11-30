package com.biblioteca.config;

import com.biblioteca.model.Autor;
import com.biblioteca.model.Livro;
import com.biblioteca.repository.AutorRepository;
import com.biblioteca.repository.LivroRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Dados de exemplo para demonstração (ISBNs ilustrativos).
 * Só roda com o banco vazio. Desative com biblioteca.seed=false.
 */
@Component
@ConditionalOnProperty(name = "biblioteca.seed", havingValue = "true", matchIfMissing = true)
public class DadosIniciais implements CommandLineRunner {

    private final AutorRepository autorRepository;
    private final LivroRepository livroRepository;

    public DadosIniciais(AutorRepository autorRepository, LivroRepository livroRepository) {
        this.autorRepository = autorRepository;
        this.livroRepository = livroRepository;
    }

    @Override
    public void run(String... args) {
        if (autorRepository.count() > 0) {
            return;
        }
        Autor machado = autorRepository.save(new Autor("Machado de Assis", "Brasileira"));
        Autor orwell = autorRepository.save(new Autor("George Orwell", "Britânica"));
        autorRepository.save(new Autor("Clarice Lispector", "Brasileira"));

        livroRepository.save(new Livro("Dom Casmurro", "9788500000011", 1899, machado));
        livroRepository.save(new Livro("Memórias Póstumas de Brás Cubas", "9788500000028", 1881, machado));
        livroRepository.save(new Livro("1984", "9780451524935", 1949, orwell));
        livroRepository.save(new Livro("A Revolução dos Bichos", "9788500000035", 1945, orwell));
    }
}
