package com.iset.gestion_projet.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iset.gestion_projet.DTOS.AIAnalyzeRequest;
import com.iset.gestion_projet.DTOS.AIAnalyzeResponse;
import com.iset.gestion_projet.DTOS.AITechnicalTicket;
import com.iset.gestion_projet.entity.*;
import com.iset.gestion_projet.repository.EquipeRepository;
import com.iset.gestion_projet.repository.MembreRepository;
import com.iset.gestion_projet.repository.SousTicketRepository;
import com.iset.gestion_projet.repository.TacheRepository;
import com.iset.gestion_projet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIService {

    private final SousTicketRepository sousTicketRepository;
    private final TacheRepository tacheRepository;
    private final UserRepository userRepository;
    private final EquipeRepository equipeRepository;
    private final MembreRepository membreRepository;
    private final EquipeService equipeService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ai.service.url:http://localhost:8000}")
    private String aiServiceUrl;

    private static final Map<String, Priorite> PRIORITY_MAP = Map.of(
            "LOW", Priorite.BASSE,
            "MEDIUM", Priorite.MOYENNE,
            "HIGH", Priorite.HAUTE,
            "CRITICAL", Priorite.CRITIQUE
    );

    public AIAnalyzeResponse analyserEtCreerSousTickets(Ticket ticket) {

        log.info("🤖 Début analyse IA pour ticket #{} : '{}'",
                ticket.getId(),
                ticket.getTitre());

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

    public String analyze(String prompt) {

        String url = aiServiceUrl + "/api/v1/analyze-text";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> entity =
                new HttpEntity<>(Map.of("prompt", prompt), headers);

        try {
            log.info("📡 Appel microservice IA (texte libre) : POST {}", url);

            ResponseEntity<Map> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    Map.class
            );

            if (response.getBody() != null &&
                    response.getBody().containsKey("result")) {
                return response.getBody().get("result").toString();
            }

            return "Aucune réponse du service IA.";

        } catch (Exception e) {
            log.error("❌ Erreur lors de l'analyse IA : {}", e.getMessage());
            return "Service IA indisponible. Veuillez réessayer plus tard.";
        }
    }

    public List<Tache> genererTachesPourSousTicket(SousTicket sousTicket) {

        String equipeNom = sousTicket.getEquipe() != null
                ? sousTicket.getEquipe().getNom()
                : "Equipe technique";

        String prompt = String.format(
                "Retourne UNIQUEMENT un tableau JSON valide, sans texte avant, sans texte après, " +
                        "sans balises markdown, sans explication. " +
                        "Juste le JSON brut qui commence par [ et finit par ].\n\n" +

                        "Décompose ce sous-ticket en 3 tâches techniques concrètes:\n" +
                        "Sous-ticket: %s\n" +
                        "Description: %s\n" +
                        "Equipe: %s\n\n" +

                        "Format OBLIGATOIRE (exactement comme ceci):\n" +
                        "[{\"titre\":\"...\",\"description\":\"...\",\"priorite\":\"HAUTE\"}," +
                        "{\"titre\":\"...\",\"description\":\"...\",\"priorite\":\"MOYENNE\"}," +
                        "{\"titre\":\"...\",\"description\":\"...\",\"priorite\":\"BASSE\"}]",

                sousTicket.getTitre(),
                sousTicket.getDescription(),
                equipeNom
        );

        String iaResponse = analyze(prompt);

        log.info("🤖 Réponse IA tâches pour '{}' : {}",
                sousTicket.getTitre(),
                iaResponse);

        List<Tache> taches = parseTaches(iaResponse, sousTicket);

        if (sousTicket.getEquipe() != null) {
            assignerMembreParEquipe(taches, sousTicket.getEquipe());
        } else {
            assignerMembreParNomEquipe(taches, equipeNom);
        }

        return taches;
    }

    private AIAnalyzeResponse appellerMicroserviceIA(Ticket ticket) {

        String url = aiServiceUrl + "/api/v1/analyze";

        AIAnalyzeRequest request = AIAnalyzeRequest.builder()
                .title(ticket.getTitre())
                .description(ticket.getDescription())
                .ticketId(ticket.getId().toString())
                .priority(ticket.getPriorite() != null
                        ? ticket.getPriorite().name().toUpperCase()
                        : "MEDIUM")
                .build();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<AIAnalyzeRequest> entity = new HttpEntity<>(request, headers);

        try {
            log.info("📡 Appel microservice IA : POST {}", url);

            ResponseEntity<AIAnalyzeResponse> response =
                    restTemplate.exchange(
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

        if (aiResponse.getTechnicalTickets() == null ||
                aiResponse.getTechnicalTickets().isEmpty()) {
            log.info("ℹ️ Aucun système détecté — aucun sous-ticket créé");
            return Collections.emptyList();
        }

        List<SousTicket> existing = sousTicketRepository.findByTicketId(ticket.getId());

        if (!existing.isEmpty()) {
            existing.forEach(st ->
                    tacheRepository.deleteAll(
                            tacheRepository.findBySousTicketId(st.getId())
                    )
            );
            sousTicketRepository.deleteAll(existing);
        }

        List<SousTicket> crees = new ArrayList<>();

        for (AITechnicalTicket aiTicket : aiResponse.getTechnicalTickets()) {

            Equipe equipeEntity = equipeService.findOrCreateBySysteme(aiTicket.getSystem());

            SousTicket sousTicket = SousTicket.builder()
                    .titre(aiTicket.getTitle())
                    .description(aiTicket.getDescription())
                    .priorite(mapperPriorite(aiTicket.getPriority()))
                    .systemeImpacte(aiTicket.getSystem())
                    .equipe(equipeEntity)
                    .generePar("IA - Llama3")
                    .ticket(ticket)
                    .build();

            SousTicket saved = sousTicketRepository.save(sousTicket);
            crees.add(saved);

            log.info("  ✅ SousTicket créé → [{}] {} (équipe: {} id:{})",
                    aiTicket.getSystem(),
                    aiTicket.getTitle(),
                    equipeEntity.getNom(),
                    equipeEntity.getId());

            List<Tache> taches = genererTachesPourSousTicket(saved);
            tacheRepository.saveAll(taches);

            log.info("  📋 {} tâche(s) générée(s) et assignée(s) pour SousTicket '{}'",
                    taches.size(),
                    saved.getTitre());
        }

        return crees;
    }

    // ── FIXED: uses MembreRepository + assigneA field ──
    private void assignerMembreParEquipe(List<Tache> taches, Equipe equipe) {

        List<Membre> membres = membreRepository.findByEquipeId(equipe.getId());

        if (membres.isEmpty()) {
            log.warn("⚠️ Aucun membre dans l'équipe '{}' (id:{}) — tâches non assignées",
                    equipe.getNom(), equipe.getId());
            return;
        }

        for (int i = 0; i < taches.size(); i++) {
            Membre membre = membres.get(i % membres.size());
            taches.get(i).setAssigneA(membre);
            log.info("  👤 Tâche '{}' assignée à {} {} (équipe: {})",
                    taches.get(i).getTitre(),
                    membre.getNom(),
                    membre.getPrenom(),
                    equipe.getNom());
        }
    }

    // ── FIXED: uses MembreRepository + assigneA field ──
    private void assignerMembreParNomEquipe(List<Tache> taches, String nomEquipe) {

        List<Membre> membres = membreRepository.findByEquipeNom(nomEquipe);

        if (membres.isEmpty()) {
            log.warn("⚠️ Aucun membre trouvé pour l'équipe '{}' — tâches non assignées", nomEquipe);
            return;
        }

        for (int i = 0; i < taches.size(); i++) {
            Membre membre = membres.get(i % membres.size());
            taches.get(i).setAssigneA(membre);
            log.info("  👤 Tâche '{}' assignée à {} {}",
                    taches.get(i).getTitre(),
                    membre.getNom(),
                    membre.getPrenom());
        }
    }

    private List<Tache> parseTaches(String iaResponse, SousTicket sousTicket) {

        List<Tache> taches = new ArrayList<>();

        try {
            String cleaned = iaResponse
                    .replaceAll("(?s)```json\\s*", "")
                    .replaceAll("(?s)```\\s*", "")
                    .trim();

            int start = cleaned.indexOf("[");
            int end = cleaned.lastIndexOf("]") + 1;

            if (start == -1 || end == 0) {
                log.warn("⚠️ Aucun tableau JSON trouvé dans : {}", cleaned);
                return fallbackTache(sousTicket);
            }

            String json = cleaned.substring(start, end);
            log.info("🔍 JSON extrait : {}", json);

            List<Map<String, String>> list =
                    objectMapper.readValue(json, new TypeReference<>() {});

            for (Map<String, String> item : list) {
                taches.add(
                        Tache.builder()
                                .titre(item.getOrDefault("titre", "Tâche sans titre"))
                                .description(item.getOrDefault("description", ""))
                                .priorite(parsePriorite(item.get("priorite")))
                                .statut(Statut.A_faire)
                                .sousTicket(sousTicket)
                                .build()
                );
            }

            log.info("✅ {} tâches parsées avec succès", taches.size());

        } catch (Exception e) {
            log.warn("⚠️ Parse IA échoué, tâche par défaut créée. Erreur: {}", e.getMessage());
            return fallbackTache(sousTicket);
        }

        return taches;
    }

    private List<Tache> fallbackTache(SousTicket sousTicket) {
        return List.of(
                Tache.builder()
                        .titre("Traiter : " + sousTicket.getTitre())
                        .description(sousTicket.getDescription())
                        .priorite(Priorite.MOYENNE)
                        .statut(Statut.A_faire)
                        .sousTicket(sousTicket)
                        .build()
        );
    }

    private Priorite parsePriorite(String p) {
        if (p == null) return Priorite.MOYENNE;
        return switch (p.trim().toUpperCase()) {
            case "HAUTE", "HIGH"         -> Priorite.HAUTE;
            case "BASSE", "LOW"          -> Priorite.BASSE;
            case "CRITIQUE", "CRITICAL"  -> Priorite.CRITIQUE;
            default                      -> Priorite.MOYENNE;
        };
    }

    private Priorite mapperPriorite(String prioriteIA) {
        if (prioriteIA == null) return Priorite.MOYENNE;
        return PRIORITY_MAP.getOrDefault(prioriteIA.toUpperCase(), Priorite.MOYENNE);
    }
}