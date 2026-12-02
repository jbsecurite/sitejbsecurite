package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.LucieConversation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface LucieConversationRepository extends JpaRepository<LucieConversation, Long> {

    long countByReadAtIsNull();

    List<LucieConversation> findTop5ByOrderByUpdatedAtDesc();

    List<LucieConversation> findAllByOrderByUpdatedAtDesc();

    /** Mise à jour ciblée : n'écrase pas les échanges ajoutés entre-temps. */
    @Modifying
    @Transactional
    @Query("update LucieConversation c set c.emailSent = true where c.id = :id")
    void markEmailSent(@Param("id") Long id);
}
