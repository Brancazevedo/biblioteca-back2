package com.biblioteca.service;

import com.biblioteca.dto.LivroExportDTO;
import com.biblioteca.dto.LivroRequest;
import com.biblioteca.dto.LivroResponse;
import com.biblioteca.exception.ConflitoException;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.exception.RegraNegocioException;
import com.biblioteca.model.Autor;
import com.biblioteca.model.Livro;
import com.biblioteca.repository.AutorRepository;
import com.biblioteca.repository.LivroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;

@Service
public class LivroService {

    private final LivroRepository livroRepository;
    private final AutorRepository autorRepository;

    public LivroService(LivroRepository livroRepository, AutorRepository autorRepository) {
        this.livroRepository = livroRepository;
        this.autorRepository = autorRepository;
    }

    @Transactional(readOnly = true)
    public List<LivroResponse> listar(String titulo) {
        List<Livro> livros = (titulo == null || titulo.isBlank())
                ? livroRepository.findAllByOrderByTituloAsc()
                : livroRepository.findByTituloContainingIgnoreCaseOrderByTituloAsc(titulo.trim());
        return livros.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public LivroResponse buscar(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public LivroResponse criar(LivroRequest req) {
        String isbn = normalizarIsbn(req.isbn());
        validarAno(req.anoPublicacao());
        if (livroRepository.existsByIsbn(isbn)) {
            throw new ConflitoException("Já existe um livro cadastrado com o ISBN " + isbn + ".");
        }
        Autor autor = buscarAutor(req.autorId());
        Livro livro = new Livro(req.titulo().trim(), isbn, req.anoPublicacao(), autor);
        return toResponse(livroRepository.save(livro));
    }

    @Transactional
    public LivroResponse atualizar(Long id, LivroRequest req) {
        Livro livro = buscarEntidade(id);
        String isbn = normalizarIsbn(req.isbn());
        validarAno(req.anoPublicacao());
        if (livroRepository.existsByIsbnAndIdNot(isbn, id)) {
            throw new ConflitoException("Já existe outro livro cadastrado com o ISBN " + isbn + ".");
        }
        livro.setTitulo(req.titulo().trim());
        livro.setIsbn(isbn);
        livro.setAnoPublicacao(req.anoPublicacao());
        livro.setAutor(buscarAutor(req.autorId()));
        return toResponse(livro);
    }

    @Transactional
    public void excluir(Long id) {
        livroRepository.delete(buscarEntidade(id));
    }

    /** Lista de todos os livros para exportação (gerada a partir do banco). */
    @Transactional(readOnly = true)
    public List<LivroExportDTO> exportar() {
        return livroRepository.findAllByOrderByTituloAsc().stream()
                .map(l -> new LivroExportDTO(l.getTitulo(), l.getIsbn(), l.getAnoPublicacao(), l.getAutor().getNome()))
                .toList();
    }

    private Livro buscarEntidade(Long id) {
        return livroRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro com id " + id + " não encontrado."));
    }

    private Autor buscarAutor(Long autorId) {
        return autorRepository.findById(autorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Autor com id " + autorId + " não encontrado."));
    }

    // Regra: o ano de publicação não pode ser posterior ao ano atual.
    private void validarAno(Integer ano) {
        int anoAtual = Year.now().getValue();
        if (ano > anoAtual) {
            throw new RegraNegocioException(
                    "O ano de publicação (" + ano + ") não pode ser posterior ao ano atual (" + anoAtual + ").");
        }
    }

    private String normalizarIsbn(String isbn) {
        return isbn.replaceAll("[\\s-]", "").toUpperCase();
    }

    private LivroResponse toResponse(Livro l) {
        return new LivroResponse(l.getId(), l.getTitulo(), l.getIsbn(), l.getAnoPublicacao(),
                l.getAutor().getId(), l.getAutor().getNome());
    }
}
