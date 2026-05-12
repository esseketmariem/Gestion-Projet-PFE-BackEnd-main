package com.iset.gestion_projet.service;

import com.iset.gestion_projet.DTOS.TacheRequest;
import com.iset.gestion_projet.DTOS.TacheResponse;
import com.iset.gestion_projet.entity.*;
import com.iset.gestion_projet.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TacheService {

    private final TacheRepository tacheRepository;
    private final SousTicketRepository sousTicketRepository;
    private final UserRepository userRepository;

    public TacheResponse createTache(TacheRequest request) {
        SousTicket sousTicket = sousTicketRepository.findById(request.getSousTicketId())
                .orElseThrow(() -> new RuntimeException("SousTicket non trouvé"));

        User assignee = null;
        if (request.getAssigneeId() != null) {
            assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new RuntimeException("User non trouvé"));
        }

        Tache tache = Tache.builder()
                .titre(request.getTitre())
                .description(request.getDescription())
                .priorite(request.getPriorite() != null ? request.getPriorite() : Priorite.Moyenne)
                .dateLimite(request.getDateLimite())
                .sousTicket(sousTicket)
                .assignee(assignee)
                .build();

        return mapToResponse(tacheRepository.save(tache));
    }

    public TacheResponse assignerTache(Long id, Long userId) {
        Tache tache = tacheRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tache non trouvée"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User non trouvé"));
        tache.setAssignee(user);
        return mapToResponse(tacheRepository.save(tache));
    }

    // ✅ Change statut tâche + met à jour le sous-ticket automatiquement
    public TacheResponse changerStatut(Long id, Statut statut) {
        Tache tache = tacheRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tache non trouvée"));
        tache.setStatut(statut);
        tacheRepository.save(tache);

        // ✅ Vérifie si toutes les tâches du sous-ticket sont Fait
        mettreAJourSousTicket(tache.getSousTicket().getId());

        return mapToResponse(tache);
    }

    // ✅ Met à jour automatiquement le statut du sous-ticket
    private void mettreAJourSousTicket(Long sousTicketId) {
        List<Tache> taches = tacheRepository.findBySousTicketId(sousTicketId);
        if (taches.isEmpty()) return;

        boolean toutesTerminees = taches.stream()
                .allMatch(t -> t.getStatut() == Statut.Fait);

        boolean enCours = taches.stream()
                .anyMatch(t -> t.getStatut() == Statut.En_cours
                        || t.getStatut() == Statut.Fait);

        SousTicket sousTicket = sousTicketRepository.findById(sousTicketId)
                .orElseThrow(() -> new RuntimeException("SousTicket non trouvé"));

        if (toutesTerminees) {
            sousTicket.setStatut(Statut.Fait);
        } else if (enCours) {
            sousTicket.setStatut(Statut.En_cours);
        } else {
            sousTicket.setStatut(Statut.A_faire);
        }

        sousTicketRepository.save(sousTicket);
    }

    public List<TacheResponse> getBySousTicket(Long sousTicketId) {
        return tacheRepository.findBySousTicketId(sousTicketId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<TacheResponse> getByAssignee(Long userId) {
        return tacheRepository.findByAssigneeId(userId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public Map<String, Object> calculerProgression(Long sousTicketId) {
        List<Tache> taches = tacheRepository.findBySousTicketId(sousTicketId);

        if (taches.isEmpty()) {
            return Map.of("sousTicketId", sousTicketId, "total", 0,
                    "termines", 0, "pourcentage", 0.0, "statuts", Map.of());
        }

        long total = taches.size();
        long termines = taches.stream()
                .filter(t -> t.getStatut() == Statut.Fait)
                .count();

        double pourcentage = Math.round((termines * 100.0 / total) * 10.0) / 10.0;

        Map<String, Long> parStatut = taches.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getStatut().name(), Collectors.counting()));

        return Map.of("sousTicketId", sousTicketId, "total", total,
                "termines", termines, "pourcentage", pourcentage, "statuts", parStatut);
    }

    private TacheResponse mapToResponse(Tache t) {
        return TacheResponse.builder()
                .id(t.getId())
                .titre(t.getTitre())
                .description(t.getDescription())
                .statut(t.getStatut())
                .priorite(t.getPriorite())
                .dateCreation(t.getDateCreation())
                .dateLimite(t.getDateLimite())
                .sousTicketId(t.getSousTicket().getId())
                .sousTicketTitre(t.getSousTicket().getTitre())
                .assigneeId(t.getAssignee() != null ? t.getAssignee().getId() : null)
                .assigneeNom(t.getAssignee() != null ? t.getAssignee().getNom() : null)
                .assigneePrenom(t.getAssignee() != null ? t.getAssignee().getPrenom() : null)
                .build();
    }
}