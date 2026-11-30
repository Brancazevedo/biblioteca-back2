package com.biblioteca.service;

import com.biblioteca.dto.AutorRequest;
import com.biblioteca.dto.AutorResponse;
import com.biblioteca.exception.ConflitoException;
import com.biblioteca.exception.RecursoNaoEncontradoException;
import com.biblioteca.model.Autor;
import com.biblioteca.repository.AutorRepository;
import com.biblioteca.repository.LivroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AutorService {

    private final AutorRepository autorRepository;
    private final LivroRepository livroRepository;

    public AutorService(AutorRepository autorRepository, LivroRepository livroRepository) {
        this.autorRepository = autorRepository;
        this.livroRepository = livroRepository;
    }

    @Transactional(readOnly = true)
    public List<AutorResponse> listar() {
        return autorRepository.findAllComLivros().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AutorResponse buscar(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public AutorResponse criar(AutorRequest req) {
        Autor autor = new Autor(req.nome().trim(), req.nacionalidade().trim());
        return toResponse(autorRepository.save(autor));
    }

    @Transactional
    public AutorResponse atualizar(Long id, AutorRequest req) {
        Autor autor = buscarEntidade(id);
        autor.setNome(req.nome().trim());
        autor.setNacionalidade(req.nacionalidade().trim());
        return toResponse(autor);
    }

    @Transactional
    public void excluir(Long id) {
        Autor autor = buscarEntidade(id);
        if (livroRepository.existsByAutorId(id)) {
            throw new ConflitoException(
                    "Não é possível excluir o autor '" + autor.getNome() + "': existem livros cadastrados para ele.");
        }
        autorRepository.delete(autor);
    }

    private Autor buscarEntidade(Long id) {
        return autorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Autor com id " + id + " não encontrado."));
    }

    private AutorResponse toResponse(Autor a) {
        return new AutorResponse(a.getId(), a.getNome(), a.getNacionalidade(), a.getLivros().size());
    }
}
