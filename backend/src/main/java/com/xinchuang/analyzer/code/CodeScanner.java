package com.xinchuang.analyzer.code;

import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;
import com.xinchuang.analyzer.code.model.CodeIssue;
import com.xinchuang.analyzer.code.visitor.OracleApiVisitor;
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
public class CodeScanner {

    private final JavaParserService javaParserService;

    public List<CodeIssue> scan(Path projectPath) {
        List<CodeIssue> allIssues = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(projectPath)) {
            List<Path> javaFiles = paths
                .filter(p -> p.toString().endsWith(".java"))
                .toList();

            for (Path javaFile : javaFiles) {
                List<CodeIssue> fileIssues = scanFile(javaFile, projectPath);
                allIssues.addAll(fileIssues);
            }
        } catch (IOException e) {
            log.error("Failed to walk project directory", e);
        }

        return allIssues;
    }

    public List<CodeIssue> scanFile(Path javaFile, Path projectPath) {
        try {
            ParseResult<CompilationUnit> result = javaParserService.parseFile(javaFile);

            if (!result.isSuccessful()) {
                log.warn("Parse failed for {}: {}", javaFile, result.getProblems());
                return new ArrayList<>();
            }

            CompilationUnit cu = result.getResult().orElseThrow();
            OracleApiVisitor visitor = new OracleApiVisitor(
                projectPath.relativize(javaFile).toString());
            cu.accept(visitor, null);

            return visitor.getIssues();

        } catch (Exception e) {
            log.error("Failed to scan file: {}", javaFile, e);
            return new ArrayList<>();
        }
    }
}
