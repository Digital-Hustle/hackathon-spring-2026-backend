package com.hustle.rag_workspace_ms.service.entity;


import com.hustle.rag_workspace_ms.enums.FileProcessingStatus;
import com.hustle.rag_workspace_ms.model.entity.DocumentMeta;

import java.util.List;
import java.util.UUID;

public interface DocumentMetaService {

    List<DocumentMeta> getAllByOwnerId(UUID workspaceId);

    DocumentMeta getById(UUID id);

    DocumentMeta create(DocumentMeta photoMetaInfo);

    DocumentMeta update(UUID id, DocumentMeta photoMetaInfo);

    void updateProcessingStatus(UUID id, FileProcessingStatus status, String errorMessage);

    void updateActivity(UUID workspaceId, UUID id, Boolean isActive);

    void delete(UUID id);

    boolean existsByWorkspaceId(UUID workspaceId);
}
