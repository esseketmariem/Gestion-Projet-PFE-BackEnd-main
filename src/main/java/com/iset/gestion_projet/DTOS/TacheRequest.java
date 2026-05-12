package com.iset.gestion_projet.DTOS;

import com.iset.gestion_projet.entity.Priorite;
import lombok.*;
import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TacheRequest {
    private String titre;
    private String description;
    private Priorite priorite;
    private LocalDate dateLimite;
    private Long sousTicketId;
    private Long assigneeId;
}