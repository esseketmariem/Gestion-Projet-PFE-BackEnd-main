package com.iset.gestion_projet.service;

import com.iset.gestion_projet.DTOS.UserResponse;
import com.iset.gestion_projet.Request.UserRequest;
import com.iset.gestion_projet.entity.*;
import com.iset.gestion_projet.repository.EquipeRepository;
import com.iset.gestion_projet.repository.MembreRepository;
import com.iset.gestion_projet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final EquipeRepository equipeRepository;
    private final MembreRepository membreRepository;

    // ── Shared mapper ──
    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .nom(user.getNom())
                .prenom(user.getPrenom())
                .email(user.getEmail())
                .role(user.getRole())
                .statut(user.getStatut())
                .equipeId(user.getEquipe() != null ? user.getEquipe().getId() : null)
                .equipeNom(user.getEquipe() != null ? user.getEquipe().getNom() : null)
                .build();
    }

    // ── Employee requests an account (no equipe, no password yet) ──
    public UserResponse demanderCompte(UserRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Cet email est déjà utilisé.");
        }
        User user = User.builder()
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .email(request.getEmail())
                .role(request.getRole() != null ? request.getRole() : Role.METIER)
                .statut(StatutCompte.EN_ATTENTE)
                .build();
        return toResponse(userRepository.save(user));
    }

    // ── ADMIN: creates User + Membre in the same equipe ──
    public UserResponse creerCompte(UserRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Cet email est déjà utilisé.");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new RuntimeException("Le mot de passe est obligatoire.");
        }
        if (request.getEquipeId() == null) {
            throw new RuntimeException("L'équipe est obligatoire.");
        }

        Equipe equipe = equipeRepository.findById(request.getEquipeId())
                .orElseThrow(() -> new RuntimeException("Équipe introuvable : " + request.getEquipeId()));

        // 1. Create User (can login)
        User user = User.builder()
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole() != null ? request.getRole() : Role.TECHNIQUE)
                .statut(StatutCompte.ACCEPTE)
                .equipe(equipe)
                .build();
        userRepository.save(user);

        // 2. Auto-create Membre in same equipe (gets AI task assignments)
        Membre membre = Membre.builder()
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .email(request.getEmail())
                .role(request.getRole() != null ? request.getRole().name() : "TECHNIQUE")
                .equipe(equipe)
                .build();
        membreRepository.save(membre);

        return toResponse(user);
    }

    // ── ADMIN: assign/change equipe of existing user + sync Membre ──
    public UserResponse assignerEquipe(Long userId, Long equipeId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé."));
        Equipe equipe = equipeRepository.findById(equipeId)
                .orElseThrow(() -> new RuntimeException("Équipe introuvable : " + equipeId));

        user.setEquipe(equipe);
        userRepository.save(user);

        // Sync Membre equipe too
        membreRepository.findByEquipeNom(user.getEquipe() != null ? user.getEquipe().getNom() : "")
                .stream()
                .filter(m -> m.getEmail().equals(user.getEmail()))
                .findFirst()
                .ifPresent(m -> {
                    m.setEquipe(equipe);
                    membreRepository.save(m);
                });

        return toResponse(user);
    }

    public UserResponse accepterCompte(Long id, String password) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé."));
        if (user.getStatut() != StatutCompte.EN_ATTENTE) {
            throw new RuntimeException("Ce compte a déjà été traité.");
        }
        user.setPassword(passwordEncoder.encode(password));
        user.setStatut(StatutCompte.ACCEPTE);
        userRepository.save(user);
        emailService.sendAccountAcceptedEmail(
                user.getEmail(), user.getNom(), user.getPrenom(), password);
        return toResponse(user);
    }

    public UserResponse refuserCompte(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé."));
        if (user.getStatut() != StatutCompte.EN_ATTENTE) {
            throw new RuntimeException("Ce compte a déjà été traité.");
        }
        user.setStatut(StatutCompte.REFUSE);
        userRepository.save(user);
        emailService.sendAccountRefusedEmail(
                user.getEmail(), user.getPrenom(), user.getNom());
        return toResponse(user);
    }

    public List<UserResponse> getDemandesEnAttente() {
        return userRepository.findByStatut(StatutCompte.EN_ATTENTE)
                .stream().map(this::toResponse).toList();
    }

    public UserResponse getUserById(Long id) {
        return toResponse(userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé.")));
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream().map(this::toResponse).toList();
    }

    public List<UserResponse> getByRole(Role role) {
        return userRepository.findByRole(role)
                .stream().map(this::toResponse).toList();
    }

    public UserResponse updateUser(Long id, UserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé."));
        if (!user.getEmail().equals(request.getEmail())) {
            if (userRepository.findByEmail(request.getEmail()).isPresent()) {
                throw new RuntimeException("Cet email est déjà utilisé.");
            }
        }
        user.setNom(request.getNom());
        user.setPrenom(request.getPrenom());
        user.setEmail(request.getEmail());
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        user.setRole(request.getRole());

        if (request.getEquipeId() != null) {
            Equipe equipe = equipeRepository.findById(request.getEquipeId())
                    .orElseThrow(() -> new RuntimeException("Équipe introuvable : " + request.getEquipeId()));
            user.setEquipe(equipe);
        }

        return toResponse(userRepository.save(user));
    }

    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new RuntimeException("Utilisateur non trouvé.");
        }
        userRepository.deleteById(id);
    }

    public User login(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Email introuvable."));
        if (user.getStatut() != StatutCompte.ACCEPTE) {
            throw new RuntimeException("Compte non encore activé ou refusé.");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Mot de passe incorrect.");
        }
        return user;
    }
}