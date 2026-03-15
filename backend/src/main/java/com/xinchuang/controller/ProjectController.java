package com.xinchuang.controller;

import com.xinchuang.annotation.Auditable;
import com.xinchuang.dto.ProjectResponse;
import com.xinchuang.enums.SourceType;
import com.xinchuang.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    @Auditable(action = "CREATE_PROJECT", resourceType = "PROJECT")
    public ResponseEntity<ProjectResponse> createProject(
        @RequestParam String name,
        @RequestParam(required = false) String description,
        @RequestParam SourceType sourceType,
        @RequestParam(required = false) String gitUrl,
        @RequestParam(required = false) MultipartFile file) {

        ProjectResponse project = projectService.createProject(
            name, description, sourceType, gitUrl, file, getCurrentUser());

        return ResponseEntity.ok(project);
    }

    @GetMapping
    public ResponseEntity<Page<ProjectResponse>> listProjects(
        @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(projectService.listProjects(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProject(@PathVariable UUID id) {
        return ResponseEntity.ok(projectService.getProject(id));
    }

    @DeleteMapping("/{id}")
    @Auditable(action = "DELETE_PROJECT", resourceType = "PROJECT")
    public ResponseEntity<Void> deleteProject(@PathVariable UUID id) {
        projectService.deleteProject(id);
        return ResponseEntity.ok().build();
    }

    private User getCurrentUser() {
        return null;
    }
}
