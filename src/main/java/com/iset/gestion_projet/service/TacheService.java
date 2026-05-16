package com.iset.gestion_projet.service;

import com.iset.gestion_projet.DTOS.TacheResponse;
import com.iset.gestion_projet.entity.*;
import com.iset.gestion_projet.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TacheService {

    private final TacheRepository tacheRepository;
    private final SousTicketRepository sousTicketRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final AIService aiService;

    public List<TacheResponse> genererTachesIA(Long sousTicketId) {
        SousTicket sousTicket = sousTicketRepository.findById(sousTicketId)
                .orElseThrow(() -> new RuntimeException("SousTicket introuvable : " + sousTicketId));

        List<Tache> taches = aiService.genererTachesPourSousTicket(sousTicket);
        List<Tache> saved = tacheRepository.saveAll(taches);
        log.info("✅ {} tâches créées et assignées pour SousTicket #{}", saved.size(), sousTicketId);

        return saved.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public TacheResponse prendreEnCharge(Long tacheId, Long employeId) {
        Tache tache = tacheRepository.findById(tacheId)
                .orElseThrow(() -> new RuntimeException("Tâche introuvable : " + tacheId));
        User employe = userRepository.findById(employeId)
                .orElseThrow(() -> new RuntimeException("Employé introuvable : " + employeId));

        tache.setAssignee(employe);
        tache.setStatut(Statut.En_cours);
        tacheRepository.save(tache);
        log.info("👤 Tâche #{} prise en charge par {} {}", tacheId, employe.getNom(), employe.getPrenom());

        return toResponse(tache);
    }

    // ── FIXED: checks assigneA (Membre) by email match with User, fallback to assignee ──
    public TacheResponse terminerTache(Long tacheId, Long employeId) {
        Tache tache = tacheRepository.findById(tacheId)
                .orElseThrow(() -> new RuntimeException("Tâche introuvable : " + tacheId));
        User employe = userRepository.findById(employeId)
                .orElseThrow(() -> new RuntimeException("Employé introuvable : " + employeId));

        // Check if user is assigned via Membre (AI assignment) or User (manual)
        boolean assignedViaMembre = tache.getAssigneA() != null &&
                tache.getAssigneA().getEmail().equals(employe.getEmail());
        boolean assignedViaUser = tache.getAssignee() != null &&
                tache.getAssignee().getId().equals(employeId);

        if (!assignedViaMembre && !assignedViaUser) {
            throw new RuntimeException("Cette tâche n'est pas assignée à l'employé #" + employeId);
        }

        if (tache.getStatut() == Statut.Fait) {
            throw new RuntimeException("La tâche #" + tacheId + " est déjà terminée");
        }

        tache.setStatut(Statut.Fait);
        tacheRepository.save(tache);
        log.info("✅ Tâche #{} terminée par employé #{}", tacheId, employeId);

        return toResponse(tache);
    }

    // ── FIXED: finds taches by both assignee (User) and assigneA (Membre) via email ──
    public List<TacheResponse> getMesTaches(Long employeId) {
        return tacheRepository.findAllTachesForUser(employeId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<TacheResponse> getBySousTicket(Long sousTicketId) {
        return tacheRepository.findBySousTicketId(sousTicketId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public String envoyerProblemeIA(Long tacheId, String probleme) {
        Tache tache = tacheRepository.findById(tacheId)
                .orElseThrow(() -> new RuntimeException("Tâche introuvable : " + tacheId));

        String prompt = String.format(
                "Un employé est bloqué sur une tâche. Propose une solution concrète en français.\n\n" +
                        "Tâche : %s\n" +
                        "Description : %s\n" +
                        "Problème signalé : %s\n\n" +
                        "Solution :",
                tache.getTitre(),
                tache.getDescription(),
                probleme
        );

        String solution = aiService.analyze(prompt);
        log.info("🤖 Solution IA pour tâche #{}: {}", tacheId, solution);
        return solution;
    }

    public Map<String, Object> calculerProgressionTicket(Long ticketId) {
        ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket introuvable : " + ticketId));

        List<SousTicket> sousTickets = sousTicketRepository.findByTicketId(ticketId);

        long totalTaches = 0;
        long tachesFaites = 0;

        for (SousTicket st : sousTickets) {
            List<Tache> taches = tacheRepository.findBySousTicketId(st.getId());
            totalTaches += taches.size();
            tachesFaites += taches.stream()
                    .filter(t -> t.getStatut() == Statut.Fait)
                    .count();
        }

        double progression = totalTaches == 0 ? 0.0
                : Math.round((tachesFaites * 100.0 / totalTaches) * 10.0) / 10.0;

        boolean ferme = progression == 100.0;
        if (ferme) {
            ticketRepository.findById(ticketId).ifPresent(ticket -> {
                ticket.setStatut(Statut.Fait);
                ticketRepository.save(ticket);
                log.info("🎉 Ticket #{} automatiquement fermé à 100%", ticketId);
            });
        }

        return Map.of(
                "ticketId",       ticketId,
                "totalTaches",    totalTaches,
                "tachesFaites",   tachesFaites,
                "progression",    progression,
                "progressionPct", progression + "%",
                "ferme",          ferme
        );
    }

    // ── reads assigneA (Membre) first, falls back to assignee (User) ──
    private TacheResponse toResponse(Tache t) {
        TacheResponse r = new TacheResponse();
        r.setId(t.getId());
        r.setTitre(t.getTitre());
        r.setDescription(t.getDescription());
        r.setStatut(t.getStatut());
        r.setPriorite(t.getPriorite());
        r.setDateCreation(t.getDateCreation());
        r.setDateLimite(t.getDateLimite());
        r.setSousTicketId(t.getSousTicket() != null ? t.getSousTicket().getId() : null);
        r.setSousTicketTitre(t.getSousTicket() != null ? t.getSousTicket().getTitre() : null);
        r.setTicketId(t.getSousTicket() != null && t.getSousTicket().getTicket() != null
                ? t.getSousTicket().getTicket().getId() : null);

        if (t.getAssigneA() != null) {
            r.setAssigneeId(t.getAssigneA().getId());
            r.setAssigneeNom(t.getAssigneA().getNom());
            r.setAssigneePrenom(t.getAssigneA().getPrenom());
        } else if (t.getAssignee() != null) {
            r.setAssigneeId(t.getAssignee().getId());
            r.setAssigneeNom(t.getAssignee().getNom());
            r.setAssigneePrenom(t.getAssignee().getPrenom());
        }

        return r;
    }
}