package com.iset.gestion_projet.DTOS;

import com.iset.gestion_projet.entity.Priorite;
import com.iset.gestion_projet.entity.Statut;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SousTicketResponse {
    private Long id;
    private String titre;
    private String description;
    private Long ticketId;
    private Priorite priorite;
    private Statut statut;
    private String systemeImpacte;
    private String equipeNom;        // ← replaces equipeResponsable
    private String generePar;
    private LocalDate dateCreation;
    private List<TacheResponse> taches;
}