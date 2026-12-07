package dev.pw2.model;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity
@Setter @Getter
public class Missao extends PanacheEntity {
    private String titulo;

    private String descricao;

    private int recompensa;
}
