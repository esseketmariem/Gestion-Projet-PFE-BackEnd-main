package com.iset.gestion_projet.service;

import com.iset.gestion_projet.DTOS.AIAnalyzeRequest;
import com.iset.gestion_projet.DTOS.AIAnalyzeResponse;
import com.iset.gestion_projet.DTOS.AITechnicalTicket;
import com.iset.gestion_projet.entity.Priorite;
import com.iset.gestion_projet.entity.SousTicket;
import com.iset.gestion_projet.entity.Ticket;
import com.iset.gestion_projet.repository.SousTicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIService {

    private final SousTicketRepository sousTicketRepository;
    private final RestTemplate restTemplate;

    @Value("${ai.service.url:http://localhost:8000}")
    private String aiServiceUrl;

    private static final Map<String, Priorite> PRIORITY_MAP = Map.of(
            "LOW",      Priorite.Basse,
            "MEDIUM",   Priorite.Moyenne,
            "HIGH",     Priorite.Haute,
            "CRITICAL", Priorite.Haute
    );

    public AIAnalyzeResponse analyserEtCreerSousTickets(Ticket ticket) {
        log.info("🤖 Début analyse IA pour ticket #{} : '{}'", ticket.getId(), ticket.getTitre());

        AIAnalyzeResponse aiResponse = appellerMicroserviceIA(ticket);

        if (aiResponse == null || !aiResponse.isSuccess()) {
            log.warn("⚠️ Analyse IA échouée pour ticket #{}", ticket.getId());
            return null;
        }

        log.info("✅ IA a détecté {} système(s) : {}",
                aiResponse.getSystemsDetected().size(),
                aiResponse.getSystemsDetected());

        List<SousTicket> sousTickets = creerSousTickets(ticket, aiResponse);
        log.info("🎫 {} sous-ticket(s) créé(s) en base", sousTickets.size());

        return aiResponse;
    }

    private AIAnalyzeResponse appellerMicroserviceIA(Ticket ticket) {
        String url = aiServiceUrl + "/api/v1/analyze";

        AIAnalyzeRequest request = AIAnalyzeRequest.builder()
                .title(ticket.getTitre())
                .description(ticket.getDescription())
                .ticketId(ticket.getId().toString())
                .priority(ticket.getPriorite() != null ? ticket.getPriorite().name().toUpperCase() : "MEDIUM")
                .build();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<AIAnalyzeRequest> entity = new HttpEntity<>(request, headers);

        try {
            log.info("📡 Appel microservice IA : POST {}", url);
            ResponseEntity<AIAnalyzeResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    AIAnalyzeResponse.class
            );
            return response.getBody();

        } catch (Exception e) {
            log.error("❌ Microservice IA indisponible : {}", e.getMessage());
            return null;
        }
    }

    private List<SousTicket> creerSousTickets(Ticket ticket, AIAnalyzeResponse aiResponse) {
        if (aiResponse.getTechnicalTickets() == null || aiResponse.getTechnicalTickets().isEmpty()) {
            log.info("ℹ️ Aucun système détecté — aucun sous-ticket créé");
            return Collections.emptyList();
        }

        // ✅ Supprime les anciens sous-tickets avant d'en créer de nouveaux
        List<SousTicket> existing = sousTicketRepository.findByTicketId(ticket.getId());
        if (!existing.isEmpty()) {
            sousTicketRepository.deleteAll(existing);
            log.info("🗑️ {} anciens sous-ticket(s) supprimés", existing.size());
        }

        List<SousTicket> crees = new ArrayList<>();

        for (AITechnicalTicket aiTicket : aiResponse.getTechnicalTickets()) {
            SousTicket sousTicket = SousTicket.builder()
                    .titre(aiTicket.getTitle())
                    .description(aiTicket.getDescription())
                    .priorite(mapperPriorite(aiTicket.getPriority()))
                    .systemeImpacte(aiTicket.getSystem())
                    .equipeResponsable(aiTicket.getSuggestedTeam())
                    .generePar("IA - Llama3")
                    .ticket(ticket)
                    .build();

            SousTicket saved = sousTicketRepository.save(sousTicket);
            crees.add(saved);
            log.info("  ✅ SousTicket créé → [{}] {}", aiTicket.getSystem(), aiTicket.getTitle());
        }

        return crees;
    }

    private Priorite mapperPriorite(String prioriteIA) {
        if (prioriteIA == null) return Priorite.Moyenne;
        return PRIORITY_MAP.getOrDefault(prioriteIA.toUpperCase(), Priorite.Moyenne);
    }
}