package com.iset.gestion_projet.DTOS;

import com.iset.gestion_projet.entity.Priorite;
import com.iset.gestion_projet.entity.Statut;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

/**
 * TicketResponse — VERSION MISE À JOUR
 *
 * Ajouter ces champs à ton TicketResponse existant.
 * Les anciens champs sont conservés à l'identique.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketResponse {

    // ── Champs existants (inchangés) ──────────────────────────
    private Long id;
    private String titre;
    private String description;
    private Statut statut;
    private Priorite priorite;
    private LocalDate dateCreation;
    private LocalDate dateSouhaite;
    private LocalDate dateMiseAJour;
    private int nombreCommentaires;
    private int nombreSousTickets;

    // ── Nouveaux champs IA (ajoutés) ──────────────────────────
    private String aiSummary;               // résumé intelligent du ticket
    private List<String> systemesDetectes;  // ["SAP", "Mobile App", "Billing"]
    private String causeRacine;             // cause probable détectée par l'IA
    private List<SousTicketResponse> sousTickets;  // sous-tickets générés
    private boolean analyseIAEffectuee;     // true si l'IA a traité ce ticket
}