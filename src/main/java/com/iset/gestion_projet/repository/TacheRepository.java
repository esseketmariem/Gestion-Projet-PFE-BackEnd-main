package com.iset.gestion_projet.repository;

import com.iset.gestion_projet.entity.Tache;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TacheRepository extends JpaRepository<Tache, Long> {

    List<Tache> findBySousTicketId(Long sousTicketId);

    // ── User assignment (manual) ──
    List<Tache> findByAssigneeId(Long userId);

    // ── Membre assignment (AI) ──
    List<Tache> findByAssigneAId(Long membreId);

    // ── FIXED: get all taches for a user — checks both assignee and assigneA by email ──
    @Query("SELECT t FROM Tache t WHERE " +
            "(t.assignee.id = :userId) OR " +
            "(t.assigneA.email = (SELECT u.email FROM User u WHERE u.id = :userId))")
    List<Tache> findAllTachesForUser(@Param("userId") Long userId);
}