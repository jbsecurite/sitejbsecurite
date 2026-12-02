package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.PublicationHistoryEntry;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PublicationHistoryRepository extends JpaRepository<PublicationHistoryEntry, Long> {

    List<PublicationHistoryEntry> findByPageSlugOrderByPublishedAtDesc(String pageSlug);
}
