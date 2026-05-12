package com.iset.gestion_projet.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Tache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titre;
    private String description;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Statut statut = Statut.A_faire;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Priorite priorite = Priorite.Moyenne;

    private LocalDate dateCreation;
    private LocalDate dateLimite;

    @ManyToOne
    @JoinColumn(name = "sous_ticket_id")
    private SousTicket sousTicket;

    @ManyToOne
    @JoinColumn(name = "assignee_id")
    private User assignee;

    @PrePersist
    public void prePersist() {
        this.dateCreation = LocalDate.now();
        if (this.statut == null) this.statut = Statut.A_faire;
    }
}