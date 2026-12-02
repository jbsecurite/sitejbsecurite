package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.QuoteRequest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuoteRequestRepository extends JpaRepository<QuoteRequest, Long> {

    long countByReadAtIsNull();

    List<QuoteRequest> findTop5ByOrderByCreatedAtDesc();

    List<QuoteRequest> findAllByOrderByCreatedAtDesc();
}
