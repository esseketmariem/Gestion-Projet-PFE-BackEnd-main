package com.iset.gestion_projet.controller;

import com.iset.gestion_projet.DTOS.TacheRequest;
import com.iset.gestion_projet.DTOS.TacheResponse;
import com.iset.gestion_projet.entity.Statut;
import com.iset.gestion_projet.service.TacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/taches")
@RequiredArgsConstructor
public class TacheController {

    private final TacheService tacheService;

    @PostMapping
    public ResponseEntity<TacheResponse> create(@RequestBody TacheRequest request) {
        return ResponseEntity.ok(tacheService.createTache(request));
    }

    @PutMapping("/{id}/assigner")
    public ResponseEntity<TacheResponse> assigner(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(tacheService.assignerTache(id, body.get("userId")));
    }

    @PutMapping("/{id}/statut")
    public ResponseEntity<TacheResponse> changerStatut(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Statut statut = Statut.valueOf(body.get("statut"));
        return ResponseEntity.ok(tacheService.changerStatut(id, statut));
    }

    @GetMapping("/sous-ticket/{sousTicketId}")
    public List<TacheResponse> getBySousTicket(@PathVariable Long sousTicketId) {
        return tacheService.getBySousTicket(sousTicketId);
    }

    @GetMapping("/assignee/{userId}")
    public List<TacheResponse> getByAssignee(@PathVariable Long userId) {
        return tacheService.getByAssignee(userId);
    }

    @GetMapping("/sous-ticket/{sousTicketId}/progression")
    public ResponseEntity<Map<String, Object>> getProgression(@PathVariable Long sousTicketId) {
        return ResponseEntity.ok(tacheService.calculerProgression(sousTicketId));
    }
}
