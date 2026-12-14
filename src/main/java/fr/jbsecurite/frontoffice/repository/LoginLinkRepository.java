package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.LoginLink;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface LoginLinkRepository extends JpaRepository<LoginLink, Long> {

    Optional<LoginLink> findByTokenHash(String tokenHash);

    /** Fait expirer tous les liens encore actifs (un seul lien valable à la fois). */
    @Modifying
    @Transactional
    @Query("update LoginLink l set l.expiresAt = :now where l.usedAt is null and l.expiresAt > :now")
    int expireActive(@Param("now") Instant now);

    /**
     * Consomme le lien en une seule requête : 1 si le lien était encore valable,
     * 0 sinon (déjà utilisé, expiré ou inconnu), même en cas de double clic.
     */
    @Modifying
    @Transactional
    @Query("update LoginLink l set l.usedAt = :now where l.tokenHash = :hash and l.usedAt is null and l.expiresAt > :now")
    int consume(@Param("hash") String tokenHash, @Param("now") Instant now);

    @Modifying
    @Transactional
    @Query("delete from LoginLink l where l.createdAt < :limit")
    int deleteCreatedBefore(@Param("limit") Instant limit);
}
