package com.xinchuang.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analysis_results")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private AnalysisTask task;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(name = "line_number")
    private Integer lineNumber;

    @Column(name = "column_number")
    private Integer columnNumber;

    @Column(name = "issue_type", length = 100)
    private String issueType;

    @Enumerated(EnumType.STRING)
    @Column(name = "issue_category", length = 50)
    private com.xinchuang.enums.IssueCategory issueCategory;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private com.xinchuang.enums.Severity severity;

    @Column(name = "original_code", columnDefinition = "TEXT")
    private String originalCode;

    @Column(name = "transformed_code", columnDefinition = "TEXT")
    private String transformedCode;

    @Column(columnDefinition = "TEXT")
    private String suggestion;

    @Column(columnDefinition = "JSONB")
    private String metadata;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
}
