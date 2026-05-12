package com.iset.gestion_projet.repository;

import com.iset.gestion_projet.entity.Tache;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TacheRepository extends JpaRepository<Tache, Long> {
    List<Tache> findBySousTicketId(Long sousTicketId);
    List<Tache> findByAssigneeId(Long userId);
}