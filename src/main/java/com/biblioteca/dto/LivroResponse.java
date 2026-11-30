package com.biblioteca.dto;

public record LivroResponse(Long id, String titulo, String isbn, Integer anoPublicacao,
                            Long autorId, String autorNome) {
}
