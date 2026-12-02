package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.JobApplication;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    long countByReadAtIsNull();

    List<JobApplication> findTop5ByOrderByCreatedAtDesc();

    List<JobApplication> findAllByOrderByCreatedAtDesc();
}
