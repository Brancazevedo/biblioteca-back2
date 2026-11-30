package com.biblioteca.exception;

/** Conflito com o estado atual dos dados (ISBN duplicado, autor com livros) -> HTTP 409. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
