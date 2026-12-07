package dev.pw2.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record MissaoRequest(@NotBlank String titulo, String descricao, @Min(1) int recompensa) {}
