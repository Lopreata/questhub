package dev.pw2.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Setter @Getter
@NoArgsConstructor
public class Pontuacao extends PanacheEntityBase {
    @Id
    private Long usuarioId;

    private int pontos;

    public Pontuacao(Long usuarioId, int pontos) {
        this.usuarioId = usuarioId;
        this.pontos = pontos;
    }
}
