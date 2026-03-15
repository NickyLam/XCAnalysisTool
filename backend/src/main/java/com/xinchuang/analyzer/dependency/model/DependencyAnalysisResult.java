package com.xinchuang.analyzer.dependency.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DependencyAnalysisResult {

    private int totalDependencies;
    private int incompatibleCount;
    private List<Dependency> dependencies;
    private List<DependencyIssue> issues;
}
