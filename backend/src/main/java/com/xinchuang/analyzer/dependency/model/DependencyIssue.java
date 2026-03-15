package com.xinchuang.analyzer.dependency.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DependencyIssue {

    private Dependency dependency;
    private String rule;
    private String severity;
    private String suggestion;
    private String filePath;
}
