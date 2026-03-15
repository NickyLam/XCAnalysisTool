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
public class PomAnalysisResult {

    private String groupId;
    private String artifactId;
    private String version;
    private List<Dependency> dependencies;
}
