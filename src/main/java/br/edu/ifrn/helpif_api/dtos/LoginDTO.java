package br.edu.ifrn.helpif_api.dtos;

import jakarta.validation.constraints.*;

public record LoginDTO(@NotBlank @Email String email, @NotBlank @Size(max = 72) String senha) {}
