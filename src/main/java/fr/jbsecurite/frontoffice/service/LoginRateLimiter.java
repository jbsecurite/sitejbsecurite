package fr.jbsecurite.frontoffice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Limites des demandes de lien de connexion, sur une fenêtre glissante de 15 minutes :
 * <ul>
 *   <li>par adresse IP, toutes demandes confondues (vérifié AVANT de comparer
 *       l'adresse saisie, pour ne rien laisser deviner) ;</li>
 *   <li>tous visiteurs confondus, nombre d'e-mails réellement envoyés.</li>
 * </ul>
 * Compteurs en mémoire : ils repartent à zéro au redémarrage de l'application.
 */
@Component
public class LoginRateLimiter {

    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_TRACKED_IPS = 10_000;

    private final int maxRequestsPerIp;
    private final int maxSends;
    private final Map<String, Deque<Instant>> requestsByIp = new HashMap<>();
    private final Deque<Instant> sends = new ArrayDeque<>();

    public LoginRateLimiter(@Value("${app.auth.max-requests-per-ip:5}") int maxRequestsPerIp,
                            @Value("${app.auth.max-sends:3}") int maxSends) {
        this.maxRequestsPerIp = maxRequestsPerIp;
        this.maxSends = maxSends;
    }

    /** Compte une demande venant de cette IP ; false si la limite est atteinte. */
    public synchronized boolean tryRequest(String ip) {
        Instant now = Instant.now();
        if (requestsByIp.size() > MAX_TRACKED_IPS) {
            requestsByIp.values().removeIf(q -> { prune(q, now); return q.isEmpty(); });
        }
        Deque<Instant> requests = requestsByIp.computeIfAbsent(ip, k -> new ArrayDeque<>());
        return take(requests, maxRequestsPerIp, now);
    }

    /** Compte un envoi réel d'e-mail ; false si la limite globale est atteinte. */
    public synchronized boolean trySend() {
        return take(sends, maxSends, Instant.now());
    }

    /** Remise à zéro (tests). */
    public synchronized void reset() {
        requestsByIp.clear();
        sends.clear();
    }

    private static boolean take(Deque<Instant> events, int max, Instant now) {
        prune(events, now);
        if (events.size() >= max) {
            return false;
        }
        events.addLast(now);
        return true;
    }

    private static void prune(Deque<Instant> events, Instant now) {
        Instant limit = now.minus(WINDOW);
        while (!events.isEmpty() && events.peekFirst().isBefore(limit)) {
            events.pollFirst();
        }
    }
}
