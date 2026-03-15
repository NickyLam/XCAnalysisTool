package com.xinchuang.analyzer.dependency.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Dependency {

    private String groupId;
    private String artifactId;
    private String version;
    private String scope;
}
