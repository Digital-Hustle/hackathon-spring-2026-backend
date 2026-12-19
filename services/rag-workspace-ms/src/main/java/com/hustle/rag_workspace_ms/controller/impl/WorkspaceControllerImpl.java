package com.hustle.rag_workspace_ms.controller.impl;

import com.hustle.rag_workspace_ms.controller.WorkspaceController;
import com.hustle.rag_workspace_ms.dto.WorkspaceDto;
import com.hustle.rag_workspace_ms.dto.request.UpdateWorkspaceFavouriteRq;
import com.hustle.rag_workspace_ms.dto.request.UpdateWorkspaceRq;
import com.hustle.rag_workspace_ms.dto.response.WorkspacesRs;
import com.hustle.rag_workspace_ms.mapper.WorkspaceMapper;
import com.hustle.rag_workspace_ms.model.entity.Workspace;
import com.hustle.rag_workspace_ms.service.entity.WorkspaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.RequestAttribute;

import java.util.UUID;

// TODO
//  что там с favourite и isActive +
//  получение workspace по id + (но тут ещё поле на tag нужно поменять)
//  добавление сообщения в чат +
//  удаление файла
//  при загрузке первого файла нейронка на основании контента предлагает title для workspace
//  нейронка, которая отвечает в чате

@RestController
@RequiredArgsConstructor
public class WorkspaceControllerImpl implements WorkspaceController {

    private final WorkspaceService workspaceService;
    private final WorkspaceMapper workSpaceMapper;

    @Override
    public WorkspacesRs getAll(@RequestAttribute("workspaceOwnerId") UUID ownerId, Pageable pageable) {
        Page<Workspace> workspacePage = workspaceService.getAll(ownerId, pageable);

        return WorkspacesRs.builder()
                .workspacesPage(workSpaceMapper.convert(workspacePage))
                .build();
    }

    @Override
    public WorkspaceDto create(@RequestAttribute("workspaceOwnerId") UUID ownerId) {
        Workspace workspace = workspaceService.createDefault(ownerId);

        return workSpaceMapper.convert(workspace);
    }

    @Override
    public WorkspaceDto getById(@RequestAttribute("workspaceOwnerId") UUID ownerId, UUID id) {
        Workspace workspace = workspaceService.getById(id, ownerId);

        return workSpaceMapper.convert(workspace);
    }

    @Override
    public WorkspaceDto update(@RequestAttribute("workspaceOwnerId") UUID ownerId, UUID id, UpdateWorkspaceRq updateWorkspaceRq) {
        Workspace workspace = workSpaceMapper.convert(updateWorkspaceRq);
        Workspace updatedWorkspace = workspaceService.update(id, ownerId, workspace);

        return workSpaceMapper.convert(updatedWorkspace);
    }

    @Override
    public void updateFavourite(@RequestAttribute("workspaceOwnerId") UUID ownerId, UUID id, UpdateWorkspaceFavouriteRq updateWorkspaceFavouriteRq) {
        Boolean isFavourite = updateWorkspaceFavouriteRq.isFavourite();
        workspaceService.updateFavourite(id, ownerId, isFavourite);
    }
}
