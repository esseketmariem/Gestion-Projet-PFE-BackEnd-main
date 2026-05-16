package com.iset.gestion_projet.service;

import com.iset.gestion_projet.DTOS.SousTicketResponse;
import com.iset.gestion_projet.entity.SousTicket;
import com.iset.gestion_projet.entity.Statut;
import com.iset.gestion_projet.repository.SousTicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SousTicketService {

    private final SousTicketRepository sousTicketRepository;

    // ── Existant ──────────────────────────────────────────
    public SousTicket createSousTicket(SousTicket s) {
        return sousTicketRepository.save(s);
    }

    public List<SousTicket> getAll() {
        return sousTicketRepository.findAll();
    }

    // ── Nouveau : par ticket ──────────────────────────────
    public List<SousTicketResponse> getByTicketId(Long ticketId) {
        return sousTicketRepository.findByTicketId(ticketId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ── Nouveau : changer statut (employé TECHNIQUE) ──────
    public SousTicketResponse changerStatut(Long id, Statut nouveauStatut) {
        SousTicket st = sousTicketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("SousTicket non trouvé : " + id));
        st.setStatut(nouveauStatut);
        return mapToResponse(sousTicketRepository.save(st));
    }

    // ── Nouveau : % de progression d'un ticket ────────────
    public Map<String, Object> calculerProgression(Long ticketId) {
        List<SousTicket> tous = sousTicketRepository.findByTicketId(ticketId);

        if (tous.isEmpty()) {
            return Map.of(
                    "ticketId", ticketId,
                    "total", 0,
                    "termines", 0,
                    "pourcentage", 0.0,
                    "statuts", Map.of()
            );
        }

        long total = tous.size();
        long termines = tous.stream()
                .filter(st -> st.getStatut() == Statut.Approuvé)
                .count();

        double pourcentage = Math.round((termines * 100.0 / total) * 10.0) / 10.0;

        Map<String, Long> parStatut = tous.stream()
                .collect(Collectors.groupingBy(
                        st -> st.getStatut().name(),
                        Collectors.counting()
                ));

        return Map.of(
                "ticketId", ticketId,
                "total", total,
                "termines", termines,
                "pourcentage", pourcentage,
                "statuts", parStatut
        );
    }

    // ── Mapping ───────────────────────────────────────────
    private SousTicketResponse mapToResponse(SousTicket st) {
        return SousTicketResponse.builder()
                .id(st.getId())
                .titre(st.getTitre())
                .description(st.getDescription())
                .ticketId(st.getTicket().getId())
                .priorite(st.getPriorite())
                .statut(st.getStatut())
                .systemeImpacte(st.getSystemeImpacte())
                .equipeNom(st.getEquipe() != null ? st.getEquipe().getNom() : null)                .generePar(st.getGenerePar())
                .dateCreation(st.getDateCreation())
                .build();
    }
}