package com.iset.gestion_projet.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SousTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titre;
    private String description;

    // Champs IA
    private String systemeImpacte;
    private String equipeResponsable;
    private String generePar;
    private LocalDate dateCreation;

    @Enumerated(EnumType.STRING)
    private Priorite priorite;

    @Enumerated(EnumType.STRING)
    private Statut statut;

    @ManyToOne
    @JoinColumn(name = "ticket_id")
    private Ticket ticket;

    @PrePersist
    public void prePersist() {
        this.dateCreation = LocalDate.now();
        if (this.statut == null) this.statut = Statut.A_faire;
        if (this.generePar == null) this.generePar = "IA - Llama3";
    }
}