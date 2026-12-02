package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.ImageSlot;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ImageSlotRepository extends JpaRepository<ImageSlot, Long> {

    Optional<ImageSlot> findBySlug(String slug);

    boolean existsByCurrentMediaId(Long mediaAssetId);

    List<ImageSlot> findByCurrentMediaId(Long mediaAssetId);
}
