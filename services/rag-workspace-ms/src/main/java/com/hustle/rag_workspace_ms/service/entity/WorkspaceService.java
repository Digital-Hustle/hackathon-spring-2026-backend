package com.hustle.rag_workspace_ms.service.entity;

import com.hustle.rag_workspace_ms.model.entity.Workspace;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface WorkspaceService {

    Page<Workspace> getAll(UUID ownerId, Pageable pageable);

    Workspace getById(UUID id, UUID ownerId);

    Workspace createDefault(UUID ownerId);

    Workspace update(UUID id, UUID ownerId, Workspace workspace);

    void updateFavourite(UUID id, UUID ownerId, Boolean isFavourite);
}
