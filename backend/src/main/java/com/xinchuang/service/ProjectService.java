package com.xinchuang.service;

import com.xinchuang.dto.ProjectResponse;
import com.xinchuang.enums.ProjectStatus;
import com.xinchuang.enums.SourceType;
import com.xinchuang.model.Project;
import com.xinchuang.model.User;
import com.xinchuang.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final StorageService storageService;
    private final GitService gitService;

    @Transactional
    public ProjectResponse createProject(
        String name,
        String description,
        SourceType sourceType,
        String gitUrl,
        MultipartFile file,
        User currentUser) {

        Project project = Project.builder()
            .name(name)
            .description(description)
            .sourceType(sourceType)
            .status(ProjectStatus.CREATED)
            .createdBy(currentUser)
            .updatedBy(currentUser)
            .build();

        project = projectRepository.save(project);

        switch (sourceType) {
            case GIT -> handleGitSource(project, gitUrl);
            case JAR, SOURCE -> handleFileSource(project, file);
        }

        return ProjectResponse.from(project);
    }

    private void handleGitSource(Project project, String gitUrl) {
        project.setGitUrl(gitUrl);
        projectRepository.save(project);
    }

    private void handleFileSource(Project project, MultipartFile file) {
        if (file != null && !file.isEmpty()) {
            String objectName = storageService.uploadFile(file, "projects/" + project.getId());
            project.setUploadPath(objectName);
            projectRepository.save(project);
        }
    }

    @Transactional(readOnly = true)
    public Page<ProjectResponse> listProjects(Pageable pageable) {
        return projectRepository.findAll(pageable).map(ProjectResponse::from);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(UUID id) {
        return projectRepository.findById(id)
            .map(ProjectResponse::from)
            .orElseThrow(() -> new RuntimeException("项目不存在"));
    }

    @Transactional
    public void deleteProject(UUID id) {
        projectRepository.deleteById(id);
    }
}
