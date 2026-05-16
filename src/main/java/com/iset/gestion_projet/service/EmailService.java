package com.iset.gestion_projet.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailService {

    private JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    // Constructor with optional dependency
    public EmailService(org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSender = mailSenderProvider.getIfAvailable();
    }

    public void sendAccountAcceptedEmail(String to, String nom,
                                         String prenom, String password) {
        if (!mailEnabled || mailSender == null) {
            log.info("📧 [MAIL DISABLED] Would have sent acceptance email to: {} ({} {})", to, prenom, nom);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setFrom("zouaghimariem91@gmail.com");
            message.setSubject("Bienvenue sur notre plateforme !");
            message.setText(
                    "Bonjour " + prenom + " " + nom + ",\n\n" +
                            "Merci d'avoir rejoint notre plateforme.\n\n" +
                            "Vos identifiants de connexion :\n" +
                            "  Login        : " + to + "\n" +
                            "  Mot de passe : " + password + "\n\n" +
                            "Nous vous conseillons de changer votre mot de passe " +
                            "après votre première connexion.\n\n" +
                            "Cordialement,\nL'équipe de la plateforme"
            );
            mailSender.send(message);
            log.info("✅ Email d'acceptation envoyé à : {}", to);
        } catch (Exception e) {
            // Email échoue mais le compte est quand même accepté
            log.warn("⚠️ Impossible d'envoyer l'email à {} : {}", to, e.getMessage());
        }
    }

    public void sendAccountRefusedEmail(String to, String prenom, String nom) {
        if (!mailEnabled || mailSender == null) {
            log.info("📧 [MAIL DISABLED] Would have sent refusal email to: {} ({} {})", to, prenom, nom);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setFrom("zouaghimariem91@gmail.com");
            message.setSubject("Votre demande de compte");
            message.setText(
                    "Bonjour " + prenom + " " + nom + ",\n\n" +
                            "Nous avons bien examiné votre demande de création de compte.\n" +
                            "Malheureusement, celle-ci n'a pas pu être acceptée.\n\n" +
                            "Pour toute question, contactez l'administrateur.\n\n" +
                            "Cordialement,\nL'équipe de la plateforme"
            );
            mailSender.send(message);
            log.info("✅ Email de refus envoyé à : {}", to);
        } catch (Exception e) {
            log.warn("⚠️ Impossible d'envoyer l'email à {} : {}", to, e.getMessage());
        }
    }
}