package com.xinchuang.repository;

import com.xinchuang.model.Project;
import com.xinchuang.enums.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ProjectRepository extends JpaRepository<Project, UUID> {
    Page<Project> findByStatus(ProjectStatus status, Pageable pageable);
    Page<Project> findByCreatedBy_Id(UUID userId, Pageable pageable);
}
