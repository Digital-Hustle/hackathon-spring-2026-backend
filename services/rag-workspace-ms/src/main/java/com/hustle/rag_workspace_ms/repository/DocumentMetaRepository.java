package com.hustle.rag_workspace_ms.repository;

import com.hustle.rag_workspace_ms.enums.FileProcessingStatus;
import com.hustle.rag_workspace_ms.model.entity.DocumentMeta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DocumentMetaRepository extends JpaRepository<DocumentMeta, UUID> {

    List<DocumentMeta> findAllByWorkspaceId(UUID workspaceId);

    @Modifying
    @Query("UPDATE DocumentMeta dm SET dm.isActive = :isActive WHERE dm.id = :id AND dm.workspaceId = :workspaceId")
    int updateActivity(@Param("workspaceId") UUID workspaceId, @Param("id") UUID id,
                       @Param("isActive") Boolean isActive);

    @Modifying
    @Query("UPDATE DocumentMeta dm SET dm.status = :status, dm.errorMessage = :errorMessage WHERE dm.id = :id")
    void updateProcessingStatus(@Param("id") UUID id, @Param("status") FileProcessingStatus status,
                                @Param("errorMessage") String errorMessage);

    boolean existsByWorkspaceId(UUID workspaceId);
}
