package com.iset.gestion_projet.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titre;
    private String description;

    @Enumerated(EnumType.STRING)
    private Statut statut;

    @Enumerated(EnumType.STRING)
    private Priorite priorite;

    private LocalDate dateCreation;
    private LocalDate dateSouhaite;
    private LocalDate dateMiseAJour;

    private Long mantisIssueId;

    // ✅ Champs IA
    @Column(columnDefinition = "TEXT")
    private String aiSummary;

    @Column(columnDefinition = "TEXT")
    private String causeRacine;

    @ElementCollection
    @CollectionTable(name = "ticket_systemes", joinColumns = @JoinColumn(name = "ticket_id"))
    @Column(name = "systeme")
    private List<String> systemesDetectes;

    private boolean analyseIAEffectuee = false;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Commentaire> commentaires;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SousTicket> sousTickets;

    @PrePersist
    public void prePersist() {
        this.dateCreation  = LocalDate.now();
        this.dateMiseAJour = LocalDate.now();
        if (this.statut == null) {
            this.statut = Statut.A_faire;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.dateMiseAJour = LocalDate.now();
    }
}