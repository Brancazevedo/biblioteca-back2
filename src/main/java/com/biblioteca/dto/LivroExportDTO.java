package com.biblioteca.dto;

/** Formato de cada item do arquivo livros.json exportado. */
public record LivroExportDTO(String titulo, String isbn, Integer anoPublicacao, String autor) {
}
