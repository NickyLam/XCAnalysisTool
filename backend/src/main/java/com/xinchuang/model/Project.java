package com.xinchuang.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "projects")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "git_url", length = 500)
    private String gitUrl;

    @Column(name = "upload_path", length = 500)
    private String uploadPath;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", length = 50)
    private com.xinchuang.enums.SourceType sourceType;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    @Builder.Default
    private com.xinchuang.enums.ProjectStatus status = com.xinchuang.enums.ProjectStatus.CREATED;

    @Column(name = "target_database", length = 50)
    private String targetDatabase;

    @Column(name = "target_os", length = 50)
    private String targetOs;

    @Column(name = "target_chip", length = 50)
    private String targetChip;

    @Column(name = "java_version", length = 20)
    private String javaVersion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User updatedBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
