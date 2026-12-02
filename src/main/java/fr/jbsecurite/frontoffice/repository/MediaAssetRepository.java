package fr.jbsecurite.frontoffice.repository;

import fr.jbsecurite.frontoffice.model.MediaAsset;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {

    List<MediaAsset> findByInGalleryTrueOrderByCreatedAtDesc();

    List<MediaAsset> findByInGalleryTrueOrderByCreatedAtAsc();

    boolean existsByLegacyAssetTrue();

    List<MediaAsset> findByFeaturedTrueOrderByFeaturedOrderAsc();

    boolean existsByFeaturedTrue();
}
