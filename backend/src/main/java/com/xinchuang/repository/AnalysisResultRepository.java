package com.xinchuang.repository;

import com.xinchuang.model.AnalysisResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, UUID> {
    Page<AnalysisResult> findByTask_Id(UUID taskId, Pageable pageable);
    List<AnalysisResult> findByTask_Id(UUID taskId);
}
