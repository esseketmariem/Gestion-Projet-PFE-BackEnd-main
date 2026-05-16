package com.iset.gestion_projet.DTOS;

import com.iset.gestion_projet.entity.Priorite;
import com.iset.gestion_projet.entity.Statut;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TacheResponse {
    private Long id;
    private String titre;
    private String description;
    private Statut statut;
    private Priorite priorite;
    private LocalDateTime dateCreation;  // ✅ fixed: was LocalDate
    private LocalDate dateLimite;
    private Long sousTicketId;
    private String sousTicketTitre;
    private Long ticketId;               // ✅ added missing field
    private Long assigneeId;
    private String assigneeNom;
    private String assigneePrenom;

}