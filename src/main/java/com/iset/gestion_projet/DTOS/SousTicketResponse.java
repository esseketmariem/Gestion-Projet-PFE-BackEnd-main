package com.iset.gestion_projet.DTOS;

import com.iset.gestion_projet.entity.Priorite;
import com.iset.gestion_projet.entity.Statut;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SousTicketResponse {

    private Long id;
    private String titre;
    private String description;
    private Long ticketId;

    // Champs IA
    private Priorite priorite;
    private Statut statut;
    private String systemeImpacte;
    private String equipeResponsable;
    private String generePar;
    private LocalDate dateCreation;
}
