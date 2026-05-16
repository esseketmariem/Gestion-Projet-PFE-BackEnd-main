package com.iset.gestion_projet.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Data @Builder
@NoArgsConstructor @AllArgsConstructor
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
    private Priorite priorite = Priorite.MOYENNE;

    @Builder.Default
    private LocalDateTime dateCreation = LocalDateTime.now();
    private LocalDate dateLimite;

    @ManyToOne
    @JoinColumn(name = "sous_ticket_id")
    private SousTicket sousTicket;

    // ── FIXED: EAGER so assigneA is always loaded with the Tache ──
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "membre_id")
    private Membre assigneA;

    // ── Garde aussi User pour compatibilité existante ──
    @ManyToOne
    @JoinColumn(name = "assignee_id")
    private User assignee;
}