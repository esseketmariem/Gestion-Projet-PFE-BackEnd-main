package com.iset.gestion_projet.controller;

import com.iset.gestion_projet.DTOS.TacheResponse;
import com.iset.gestion_projet.service.TacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/taches")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TacheController {

    private final TacheService tacheService;

    // ─────────────────────────────────────────────
    // AI generates tasks for a SousTicket
    // ─────────────────────────────────────────────
    @PostMapping("/generer/{sousTicketId}")
    public ResponseEntity<List<TacheResponse>> genererTaches(
            @PathVariable Long sousTicketId
    ) {

        return ResponseEntity.ok(
                tacheService.genererTachesIA(sousTicketId)
        );
    }

    // ─────────────────────────────────────────────
    // Employee takes a task
    // ─────────────────────────────────────────────
    @PutMapping("/{tacheId}/prendre/{employeId}")
    public ResponseEntity<TacheResponse> prendreEnCharge(

            @PathVariable Long tacheId,
            @PathVariable Long employeId
    ) {

        return ResponseEntity.ok(
                tacheService.prendreEnCharge(
                        tacheId,
                        employeId
                )
        );
    }

    // ─────────────────────────────────────────────
    // Employee marks task as done
    // ─────────────────────────────────────────────
    @PutMapping("/{tacheId}/terminer/{employeId}")
    public ResponseEntity<TacheResponse> terminer(

            @PathVariable Long tacheId,
            @PathVariable Long employeId
    ) {

        return ResponseEntity.ok(
                tacheService.terminerTache(
                        tacheId,
                        employeId
                )
        );
    }

    // ─────────────────────────────────────────────
    // Employee sees his tasks
    // ─────────────────────────────────────────────
    @GetMapping("/mes-taches/{employeId}")
    public ResponseEntity<List<TacheResponse>> getMesTaches(
            @PathVariable Long employeId
    ) {

        return ResponseEntity.ok(
                tacheService.getMesTaches(employeId)
        );
    }

    // ─────────────────────────────────────────────
    // Get all tasks of a SousTicket
    // ─────────────────────────────────────────────
    @GetMapping("/sous-ticket/{sousTicketId}")
    public ResponseEntity<List<TacheResponse>> getBySousTicket(
            @PathVariable Long sousTicketId
    ) {

        return ResponseEntity.ok(
                tacheService.getBySousTicket(sousTicketId)
        );
    }

    // ─────────────────────────────────────────────
    // Employee blocked → ask AI
    // ─────────────────────────────────────────────
    @PostMapping("/{tacheId}/probleme")
    public ResponseEntity<Map<String, String>> envoyerProbleme(

            @PathVariable Long tacheId,
            @RequestParam String probleme
    ) {

        try {

            String reponseIA =
                    tacheService.envoyerProblemeIA(
                            tacheId,
                            probleme
                    );

            return ResponseEntity.ok(
                    Map.of("reponse", reponseIA)
            );

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }

    // ─────────────────────────────────────────────
    // Business Analyst: progression of a Ticket
    // ─────────────────────────────────────────────
    @GetMapping("/progression/ticket/{ticketId}")
    public ResponseEntity<Map<String, Object>> progression(
            @PathVariable Long ticketId
    ) {

        return ResponseEntity.ok(
                tacheService.calculerProgressionTicket(ticketId)
        );
    }

}