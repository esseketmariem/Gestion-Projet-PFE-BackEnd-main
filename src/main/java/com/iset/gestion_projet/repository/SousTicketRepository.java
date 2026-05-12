package com.iset.gestion_projet.repository;

import com.iset.gestion_projet.entity.SousTicket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SousTicketRepository extends JpaRepository<SousTicket, Long> {

    List<SousTicket> findByTicketId(Long ticketId);

}