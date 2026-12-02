package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.Partner;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PartnerRepository extends JpaRepository<Partner, Long> {

    List<Partner> findAllByOrderByPositionAscIdAsc();

    boolean existsByLogoId(Long logoId);
}
