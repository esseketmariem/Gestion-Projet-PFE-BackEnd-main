package com.iset.gestion_projet.service;

import com.iset.gestion_projet.DTOS.AIAnalyzeResponse;
import com.iset.gestion_projet.DTOS.SousTicketResponse;
import com.iset.gestion_projet.DTOS.TicketRequest;
import com.iset.gestion_projet.DTOS.TicketResponse;
import com.iset.gestion_projet.entity.Statut;
import com.iset.gestion_projet.entity.Ticket;
import com.iset.gestion_projet.repository.SousTicketRepository;
import com.iset.gestion_projet.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final SousTicketRepository sousTicketRepository;
    private final AIService aiService;

    public TicketResponse createTicket(TicketRequest request) {
        Ticket ticket = Ticket.builder()
                .titre(request.getTitre())
                .description(request.getDescription())
                .statut(request.getStatut())
                .priorite(request.getPriorite())
                .dateSouhaite(request.getDateSouhaite())
                .dateCreation(LocalDate.now())
                .build();

        Ticket saved = ticketRepository.save(ticket);
        return mapToResponse(saved, null);
    }

    public List<TicketResponse> getAllTickets() {
        return ticketRepository.findAll()
                .stream()
                .map(t -> mapToResponse(t, null))
                .collect(Collectors.toList());
    }

    public TicketResponse getById(Long id) {
        Ticket ticket = findTicket(id);
        return mapToResponse(ticket, null);
    }

    public TicketResponse updateTicket(Long id, TicketRequest request) {
        Ticket t = findTicket(id);
        if (t.getStatut() != Statut.A_faire) {
            throw new RuntimeException("Ce ticket ne peut pas être modifié car son statut est : " + t.getStatut());
        }
        t.setTitre(request.getTitre());
        t.setDescription(request.getDescription());
        t.setStatut(request.getStatut());
        t.setPriorite(request.getPriorite());
        t.setDateSouhaite(request.getDateSouhaite());
        t.setDateMiseAJour(LocalDate.now());
        return mapToResponse(ticketRepository.save(t), null);
    }

    public void deleteTicket(Long id) {
        ticketRepository.deleteById(id);
    }

    public List<TicketResponse> getByStatut(Statut statut) {
        return ticketRepository.findByStatut(statut)
                .stream()
                .map(t -> mapToResponse(t, null))
                .collect(Collectors.toList());
    }

    public TicketResponse approveTicket(Long id) {
        Ticket t = findTicket(id);
        if (t.getStatut() != Statut.A_faire)
            throw new RuntimeException("Ticket déjà traité");
        t.setStatut(Statut.Approuvé);
        t.setDateMiseAJour(LocalDate.now());
        return mapToResponse(ticketRepository.save(t), null);
    }

    public TicketResponse rejectTicket(Long id) {
        Ticket t = findTicket(id);
        if (t.getStatut() != Statut.A_faire)
            throw new RuntimeException("Ticket déjà traité");
        t.setStatut(Statut.Rejeté);
        t.setDateMiseAJour(LocalDate.now());
        return mapToResponse(ticketRepository.save(t), null);
    }

    // ✅ Analyse IA + sauvegarde en base
    public TicketResponse analyserTicket(Long id) {
        Ticket ticket = findTicket(id);
        AIAnalyzeResponse aiResponse = aiService.analyserEtCreerSousTickets(ticket);

        if (aiResponse != null && aiResponse.isSuccess()) {
            ticket.setAiSummary(aiResponse.getSummary());
            ticket.setCauseRacine(aiResponse.getRootCause());
            ticket.setSystemesDetectes(aiResponse.getSystemsDetected());
            ticket.setAnalyseIAEffectuee(true);
            ticket.setDateMiseAJour(LocalDate.now());
            ticketRepository.save(ticket);
        }

        return mapToResponse(ticket, aiResponse);
    }

    private TicketResponse mapToResponse(Ticket ticket, AIAnalyzeResponse aiResponse) {

        List<SousTicketResponse> sousTickets = sousTicketRepository
                .findByTicketId(ticket.getId())
                .stream()
                .map(st -> SousTicketResponse.builder()
                        .id(st.getId())
                        .titre(st.getTitre())
                        .description(st.getDescription())
                        .ticketId(st.getTicket().getId())
                        .priorite(st.getPriorite())
                        .statut(st.getStatut())
                        .systemeImpacte(st.getSystemeImpacte())
                        .equipeResponsable(st.getEquipeResponsable())
                        .generePar(st.getGenerePar())
                        .dateCreation(st.getDateCreation())
                        .build())
                .collect(Collectors.toList());

        // Priorité : données IA depuis la réponse, sinon depuis l'entité en base
        String summary = aiResponse != null ? aiResponse.getSummary() : ticket.getAiSummary();
        List<String> systemes = aiResponse != null ? aiResponse.getSystemsDetected() : ticket.getSystemesDetectes();
        String cause = aiResponse != null ? aiResponse.getRootCause() : ticket.getCauseRacine();
        boolean analyseEffectuee = aiResponse != null ? aiResponse.isSuccess() : ticket.isAnalyseIAEffectuee();

        return TicketResponse.builder()
                .id(ticket.getId())
                .titre(ticket.getTitre())
                .description(ticket.getDescription())
                .statut(ticket.getStatut())
                .priorite(ticket.getPriorite())
                .dateCreation(ticket.getDateCreation())
                .dateSouhaite(ticket.getDateSouhaite())
                .dateMiseAJour(ticket.getDateMiseAJour())
                .nombreCommentaires(ticketRepository.countCommentairesByTicketId(ticket.getId()))
                .nombreSousTickets(sousTickets.size())
                .sousTickets(sousTickets)
                .aiSummary(summary)
                .systemesDetectes(systemes != null ? systemes : Collections.emptyList())
                .causeRacine(cause)
                .analyseIAEffectuee(analyseEffectuee)
                .build();
    }

    private Ticket findTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
    }
}