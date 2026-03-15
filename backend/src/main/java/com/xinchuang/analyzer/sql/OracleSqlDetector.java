package com.xinchuang.analyzer.sql;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Slf4j
public class OracleSqlDetector {

    private static final Pattern DECODE_PATTERN = Pattern.compile("\\bDECODE\\s*\\(", Pattern.CASE_INSENSITIVE);
    private static final Pattern NVL_PATTERN = Pattern.compile("\\bNVL\\s*\\(", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONNECT_BY_PATTERN = Pattern.compile("\\bCONNECT\\s+BY\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROWNUM_PATTERN = Pattern.compile("\\bROWNUM\\b", Pattern.CASE_INSENSITIVE);

    public List<SqlIssue> detectOracleSyntax(String sql, String filePath) {
        List<SqlIssue> issues = new ArrayList<>();

        detectPattern(DECODE_PATTERN, sql, filePath, "DECODE", "转换为 CASE WHEN", "MEDIUM", issues);
        detectPattern(NVL_PATTERN, sql, filePath, "NVL", "转换为 COALESCE（达梦兼容 NVL）", "LOW", issues);
        detectPattern(CONNECT_BY_PATTERN, sql, filePath, "CONNECT BY", "转换为 WITH RECURSIVE", "HIGH", issues);
        detectPattern(ROWNUM_PATTERN, sql, filePath, "ROWNUM", "达梦兼容，但建议使用 ROW_NUMBER()", "LOW", issues);

        return issues;
    }

    private void detectPattern(Pattern pattern, String sql, String filePath,
                               String issueType, String suggestion, String severity,
                               List<SqlIssue> issues) {
        Matcher matcher = pattern.matcher(sql);
        if (matcher.find()) {
            int lineNumber = countLines(sql.substring(0, matcher.start()));
            issues.add(SqlIssue.builder()
                .filePath(filePath)
                .lineNumber(lineNumber)
                .issueType(issueType)
                .originalSql(matcher.group())
                .suggestion(suggestion)
                .severity(severity)
                .build());
        }
    }

    private int countLines(String text) {
        return (int) text.chars().filter(ch -> ch == '\n').count() + 1;
    }
}
