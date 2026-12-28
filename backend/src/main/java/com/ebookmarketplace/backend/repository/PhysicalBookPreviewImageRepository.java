package com.ebookmarketplace.backend.repository;

import com.ebookmarketplace.backend.entity.PhysicalBookPreviewImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PhysicalBookPreviewImageRepository extends JpaRepository<PhysicalBookPreviewImage, Long> {
    List<PhysicalBookPreviewImage> findAllByPhysicalBookIdInOrderByPhysicalBookIdAscPositionAsc(Collection<Long> bookIds);
    Optional<PhysicalBookPreviewImage> findByPhysicalBookIdAndPosition(Long bookId, int position);
    void deleteByPhysicalBookIdAndPosition(Long bookId, int position);
}
