package com.xinchuang.analyzer.dependency;

import com.xinchuang.analyzer.dependency.model.Dependency;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Slf4j
public class GradleParser {

    private static final Pattern DEPENDENCY_PATTERN = Pattern.compile(
        "(?:implementation|compileOnly|runtimeOnly|testImplementation)\\s*" +
        "\\(\\s*['\"]([^:'\"]+):([^:'\"]+):([^'\"]+)['\"]\\s*\\)"
    );

    public List<Dependency> parseGradle(Path gradlePath) {
        try {
            String content = Files.readString(gradlePath);
            List<Dependency> dependencies = new ArrayList<>();

            Matcher matcher = DEPENDENCY_PATTERN.matcher(content);
            while (matcher.find()) {
                dependencies.add(Dependency.builder()
                    .groupId(matcher.group(1))
                    .artifactId(matcher.group(2))
                    .version(matcher.group(3))
                    .build());
            }

            return dependencies;

        } catch (IOException e) {
            log.error("Failed to parse build.gradle: {}", gradlePath, e);
            throw new RuntimeException("Gradle 解析失败", e);
        }
    }
}
