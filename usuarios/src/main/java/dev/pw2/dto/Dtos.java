package dev.pw2.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class Dtos {
    private Dtos() {}

    public record CadastroRequest(@NotBlank String nome, @NotBlank @Email String email,
            @NotBlank @Size(min = 6) String senha) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String senha) {}

    public record TokenResponse(String token) {}

    public record PerfilResponse(Long id, String nome, String email, int pontos) {}

    public record PontosRequest(@Min(1) int pontos) {}

    public record RankingItem(int posicao, Long usuarioId, String nome, int pontos) {}
}
