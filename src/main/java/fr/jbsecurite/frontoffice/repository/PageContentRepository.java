package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.PageContent;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PageContentRepository extends JpaRepository<PageContent, Long> {

    Optional<PageContent> findByPageSlugAndState(String pageSlug, PageContent.State state);
}
