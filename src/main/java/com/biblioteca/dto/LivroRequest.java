package com.biblioteca.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LivroRequest(
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 200, message = "O título deve ter no máximo 200 caracteres")
        String titulo,

        // ISBN-10 (último dígito pode ser X) ou ISBN-13; hífens/espaços opcionais.
        @NotBlank(message = "O ISBN é obrigatório")
        @Pattern(regexp = "^(?:\\d[- ]?){9}[\\dXx]$|^(?:\\d[- ]?){12}\\d$",
                message = "ISBN inválido: informe 10 ou 13 dígitos (hífens opcionais)")
        String isbn,

        @NotNull(message = "O ano de publicação é obrigatório")
        @Min(value = 1, message = "O ano de publicação deve ser maior que zero")
        Integer anoPublicacao,

        @NotNull(message = "O autor é obrigatório")
        Long autorId) {
}
