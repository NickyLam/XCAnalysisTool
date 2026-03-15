package com.xinchuang.repository;

import com.xinchuang.model.AnalysisTask;
import com.xinchuang.enums.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnalysisTaskRepository extends JpaRepository<AnalysisTask, UUID> {
    Page<AnalysisTask> findByProject_Id(UUID projectId, Pageable pageable);
    List<AnalysisTask> findByStatus(TaskStatus status);
}
