package com.xinchuang.analyzer.sql.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SqlIssue {

    private String filePath;
    private Integer lineNumber;
    private String issueType;
    private String originalSql;
    private String suggestion;
    private String severity;
}
