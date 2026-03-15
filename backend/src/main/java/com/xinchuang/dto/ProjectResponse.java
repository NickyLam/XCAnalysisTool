package com.xinchuang.dto;

import com.xinchuang.enums.ProjectStatus;
import com.xinchuang.enums.SourceType;
import com.xinchuang.model.Project;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectResponse {

    private UUID id;
    private String name;
    private String description;
    private SourceType sourceType;
    private String gitUrl;
    private ProjectStatus status;
    private String targetDatabase;
    private String targetOs;
    private String targetChip;
    private String javaVersion;
    private Instant createdAt;
    private Instant updatedAt;

    public static ProjectResponse from(Project project) {
        return ProjectResponse.builder()
            .id(project.getId())
            .name(project.getName())
            .description(project.getDescription())
            .sourceType(project.getSourceType())
            .gitUrl(project.getGitUrl())
            .status(project.getStatus())
            .targetDatabase(project.getTargetDatabase())
            .targetOs(project.getTargetOs())
            .targetChip(project.getTargetChip())
            .javaVersion(project.getJavaVersion())
            .createdAt(project.getCreatedAt())
            .updatedAt(project.getUpdatedAt())
            .build();
    }
}
