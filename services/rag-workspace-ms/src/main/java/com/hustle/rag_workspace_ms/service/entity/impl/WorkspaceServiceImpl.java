package com.hustle.rag_workspace_ms.service.entity.impl;

import com.hustle.rag_workspace_ms.factory.WorkspaceFactory;
import com.hustle.rag_workspace_ms.model.entity.Workspace;
import com.hustle.rag_workspace_ms.repository.WorkspaceRepository;
import com.hustle.rag_workspace_ms.service.entity.WorkspaceService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceRepository workspaceRepository;

    @Override
    public Page<Workspace> getAll(UUID ownerId, Pageable pageable) {
        return workspaceRepository.findAllByOwnerId(ownerId, pageable);
    }

    @Override
    public Workspace getById(UUID id, UUID ownerId) {
        return workspaceRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(EntityNotFoundException::new);
    }

    @Override
    public Workspace createDefault(UUID ownerId) {
        Workspace workspace = WorkspaceFactory.newDefaultWorkspace(UUID.randomUUID()).toBuilder()
                .ownerId(ownerId).createdAt(LocalDateTime.now()).build();

        return workspaceRepository.save(workspace);
    }

    @Transactional
    @Override
    public Workspace update(UUID id, UUID ownerId, Workspace workspace) {
        Workspace current = getById(id, ownerId);
        return workspaceRepository.save(current.toBuilder()
                .title(workspace.getTitle() == null ? current.getTitle() : workspace.getTitle())
                .cardType(workspace.getCardType() == null ? current.getCardType() : workspace.getCardType())
                .icon(workspace.getIcon() == null ? current.getIcon() : workspace.getIcon())
                .type(workspace.getType() == null ? current.getType() : workspace.getType())
                .build());
    }

    @Transactional
    @Override
    public void updateFavourite(UUID id, UUID ownerId, Boolean isFavourite) {
        if (workspaceRepository.updateFavouriteByIdAndOwnerId(id, ownerId, isFavourite) == 0) {
            throw new EntityNotFoundException();
        }
    }
}
