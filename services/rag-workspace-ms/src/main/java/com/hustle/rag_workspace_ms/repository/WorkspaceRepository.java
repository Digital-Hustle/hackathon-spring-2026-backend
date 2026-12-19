package com.hustle.rag_workspace_ms.repository;

import com.hustle.rag_workspace_ms.model.entity.Workspace;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface WorkspaceRepository extends JpaRepository<Workspace, UUID> {

    Page<Workspace> findAllByOwnerId(UUID ownerId, Pageable pageable);

    Optional<Workspace> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);

    @Modifying
    @Query("UPDATE Workspace w SET w.isFavourite = :isFavourite WHERE w.id = :id AND w.ownerId = :ownerId")
    int updateFavouriteByIdAndOwnerId(@Param("id") UUID id, @Param("ownerId") UUID ownerId,
                                      @Param("isFavourite") Boolean isFavourite);
}
