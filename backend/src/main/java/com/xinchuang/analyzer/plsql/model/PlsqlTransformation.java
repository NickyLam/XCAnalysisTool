package com.xinchuang.analyzer.plsql.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlsqlTransformation {

    private String originalCode;
    private String transformedCode;
    private String rule;
    private Integer lineNumber;
    private List<String> warnings;
}
