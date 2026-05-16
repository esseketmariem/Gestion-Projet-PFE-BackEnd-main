package com.iset.gestion_projet.repository;

import com.iset.gestion_projet.entity.Equipe;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface EquipeRepository extends JpaRepository<Equipe, Long> {
    Optional<Equipe> findByNom(String nom);
    Optional<Equipe> findBySystemeAssocie(String systeme);
    List<Equipe> findByNomContainingIgnoreCase(String keyword);
    List<Equipe> findBySystemeAssocieIgnoreCase(String systeme);
}