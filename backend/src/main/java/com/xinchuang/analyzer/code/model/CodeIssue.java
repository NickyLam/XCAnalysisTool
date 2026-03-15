package com.xinchuang.analyzer.code.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeIssue {

    private String filePath;
    private Integer lineNumber;
    private String issueType;
    private String originalCode;
    private String suggestion;
    private String severity;
}
