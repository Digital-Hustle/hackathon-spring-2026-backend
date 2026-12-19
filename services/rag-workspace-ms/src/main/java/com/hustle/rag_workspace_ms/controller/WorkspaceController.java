package com.hustle.rag_workspace_ms.controller;

import com.hustle.rag_workspace_ms.dto.WorkspaceDto;
import com.hustle.rag_workspace_ms.dto.request.UpdateWorkspaceFavouriteRq;
import com.hustle.rag_workspace_ms.dto.request.UpdateWorkspaceRq;
import com.hustle.rag_workspace_ms.dto.response.WorkspacesRs;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.bind.annotation.RequestAttribute;

import java.util.UUID;

@RequestMapping("/api/v1/workspaces")
public interface WorkspaceController {

    @GetMapping
    WorkspacesRs getAll(@RequestAttribute("workspaceOwnerId") UUID ownerId, Pageable pageable);

    @PostMapping
    WorkspaceDto create(@RequestAttribute("workspaceOwnerId") UUID ownerId);

    @GetMapping("/{id}")
    WorkspaceDto getById(@RequestAttribute("workspaceOwnerId") UUID ownerId, @PathVariable UUID id);

    @PutMapping("/{id}")
    WorkspaceDto update(@RequestAttribute("workspaceOwnerId") UUID ownerId, @PathVariable UUID id, @RequestBody UpdateWorkspaceRq updateWorkspaceRq);

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateFavourite(@RequestAttribute("workspaceOwnerId") UUID ownerId, @PathVariable UUID id, @RequestBody UpdateWorkspaceFavouriteRq updateWorkspaceFavouriteRq);
}
