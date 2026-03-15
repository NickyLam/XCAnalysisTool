package com.xinchuang.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analysis_tasks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisTask {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 50)
    private com.xinchuang.enums.TaskType taskType;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    @Builder.Default
    private com.xinchuang.enums.TaskStatus status = com.xinchuang.enums.TaskStatus.PENDING;

    @Column
    @Builder.Default
    private Integer progress = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "result_summary", columnDefinition = "JSONB")
    private String resultSummary;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @UpdateTimestamp
    @Column(name = "completed_at")
    private Instant completedAt;
}
