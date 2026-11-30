package com.biblioteca.exception;

/** Violação de regra de negócio (ex.: ano de publicação futuro) -> HTTP 400. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
