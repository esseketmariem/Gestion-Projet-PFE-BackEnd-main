package com.iset.gestion_projet.repository;

import com.iset.gestion_projet.entity.Equipe;
import com.iset.gestion_projet.entity.Membre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MembreRepository extends JpaRepository<Membre, Long> {

    // récupérer tous les membres d'une équipe
    List<Membre> findByEquipe(Equipe equipe);

    // récupérer par id équipe
    List<Membre> findByEquipeId(Long equipeId);

    // récupérer par nom équipe
    List<Membre> findByEquipeNom(String nomEquipe);
}