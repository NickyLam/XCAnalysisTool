package com.xinchuang.analyzer.dependency;

import com.xinchuang.analyzer.dependency.model.*;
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
public class DependencyAnalyzer {

    private final MavenParser mavenParser;
    private final GradleParser gradleParser;
    private final DependencyMatcher dependencyMatcher;

    public DependencyAnalysisResult analyze(Path projectPath) {
        List<Dependency> allDependencies = new ArrayList<>();
        List<DependencyIssue> allIssues = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(projectPath)) {
            List<Path> pomFiles = paths
                .filter(p -> p.getFileName().toString().equals("pom.xml"))
                .toList();

            for (Path pomFile : pomFiles) {
                PomAnalysisResult pomResult = mavenParser.parsePom(pomFile);
                allDependencies.addAll(pomResult.getDependencies());

                List<DependencyIssue> issues = dependencyMatcher.match(pomResult.getDependencies());
                for (DependencyIssue issue : issues) {
                    issue.setFilePath(pomFile.toString());
                }
                allIssues.addAll(issues);
            }
        } catch (IOException e) {
            log.error("Failed to walk project directory", e);
        }

        try (Stream<Path> paths = Files.walk(projectPath)) {
            List<Path> gradleFiles = paths
                .filter(p -> p.getFileName().toString().equals("build.gradle") ||
                           p.getFileName().toString().equals("build.gradle.kts"))
                .toList();

            for (Path gradleFile : gradleFiles) {
                List<Dependency> gradleDeps = gradleParser.parseGradle(gradleFile);
                allDependencies.addAll(gradleDeps);

                List<DependencyIssue> issues = dependencyMatcher.match(gradleDeps);
                for (DependencyIssue issue : issues) {
                    issue.setFilePath(gradleFile.toString());
                }
                allIssues.addAll(issues);
            }
        } catch (IOException e) {
            log.error("Failed to walk project directory", e);
        }

        return DependencyAnalysisResult.builder()
            .totalDependencies(allDependencies.size())
            .incompatibleCount(allIssues.size())
            .dependencies(allDependencies)
            .issues(allIssues)
            .build();
    }
}
