package dev.pw2.model;

import java.time.LocalDateTime;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = { "usuarioId", "missaoId" }))
@Setter @Getter
public class Conclusao extends PanacheEntity {
    private Long usuarioId;

    private Long missaoId;

    private LocalDateTime data;

    private String status;
}
