package com.iset.gestion_projet.controller;

import com.iset.gestion_projet.DTOS.SousTicketResponse;
import com.iset.gestion_projet.entity.SousTicket;
import com.iset.gestion_projet.entity.Statut;
import com.iset.gestion_projet.service.SousTicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sous-tickets")
@RequiredArgsConstructor
public class SousTicketController {

    private final SousTicketService sousTicketService;

    // Existant
    @PostMapping
    public SousTicket create(@RequestBody SousTicket s) {
        return sousTicketService.createSousTicket(s);
    }

    @GetMapping
    public List<SousTicket> getAll() {
        return sousTicketService.getAll();
    }

    // Nouveau : sous-tickets d'un ticket
    @GetMapping("/ticket/{ticketId}")
    public List<SousTicketResponse> getByTicket(@PathVariable Long ticketId) {
        return sousTicketService.getByTicketId(ticketId);
    }

    // Nouveau : changer statut (employé TECHNIQUE)
    @PutMapping("/{id}/statut")
    public ResponseEntity<SousTicketResponse> changerStatut(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Statut statut = Statut.valueOf(body.get("statut"));
        return ResponseEntity.ok(sousTicketService.changerStatut(id, statut));
    }

    // Nouveau : % de progression d'un ticket
    @GetMapping("/ticket/{ticketId}/progression")
    public ResponseEntity<Map<String, Object>> getProgression(
            @PathVariable Long ticketId) {
        return ResponseEntity.ok(sousTicketService.calculerProgression(ticketId));
    }
}