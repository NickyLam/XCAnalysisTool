package com.xinchuang.model;

import com.xinchuang.enums.ProjectStatus;
import com.xinchuang.enums.SourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTest {

    @Test
    void shouldCreateProject() {
        Project project = Project.builder()
            .name("Test Project")
            .description("Test Description")
            .sourceType(SourceType.GIT)
            .gitUrl("https://github.com/test/repo.git")
            .build();

        assertEquals("Test Project", project.getName());
        assertEquals(SourceType.GIT, project.getSourceType());
        assertEquals(ProjectStatus.CREATED, project.getStatus());
    }
}
