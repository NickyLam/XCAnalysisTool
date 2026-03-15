package com.xinchuang.analyzer.sql;

import com.xinchuang.analyzer.sql.model.SqlIssue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
@Slf4j
public class SqlAnalyzer {

    private final OracleSqlDetector oracleSqlDetector;

    public List<SqlIssue> analyze(Path projectPath) {
        List<SqlIssue> allIssues = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(projectPath)) {
            List<Path> sqlFiles = paths
                .filter(p -> p.toString().endsWith(".sql"))
                .toList();

            for (Path sqlFile : sqlFiles) {
                List<SqlIssue> fileIssues = analyzeFile(sqlFile, projectPath);
                allIssues.addAll(fileIssues);
            }
        } catch (IOException e) {
            log.error("Failed to walk project directory", e);
        }

        return allIssues;
    }

    public List<SqlIssue> analyzeFile(Path sqlFile, Path projectPath) {
        try {
            String sql = Files.readString(sqlFile);
            String relativePath = projectPath.relativize(sqlFile).toString();
            return oracleSqlDetector.detectOracleSyntax(sql, relativePath);
        } catch (IOException e) {
            log.error("Failed to read SQL file: {}", sqlFile, e);
            return new ArrayList<>();
        }
    }
}
