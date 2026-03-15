package com.xinchuang.analyzer.dependency;

import com.xinchuang.analyzer.dependency.model.Dependency;
import com.xinchuang.analyzer.dependency.model.DependencyIssue;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class DependencyMatcher {

    private List<DependencyRule> rules;

    public DependencyMatcher() {
        this.rules = loadRules();
    }

    private List<DependencyRule> loadRules() {
        try {
            Path rulesPath = Paths.get("src/main/resources/rules/dependency-rules.yml");
            if (!Files.exists(rulesPath)) {
                rulesPath = Paths.get("backend/src/main/resources/rules/dependency-rules.yml");
            }
            
            if (!Files.exists(rulesPath)) {
                log.warn("Dependency rules file not found, using empty rules");
                return new ArrayList<>();
            }

            Yaml yaml = new Yaml();
            try (InputStream inputStream = Files.newInputStream(rulesPath)) {
                Map<String, Object> data = yaml.load(inputStream);
                if (data == null) {
                    return new ArrayList<>();
                }
                
                List<Map<String, Object>> rulesData = (List<Map<String, Object>>) data.get("rules");
                if (rulesData == null) {
                    return new ArrayList<>();
                }
                
                List<DependencyRule> loadedRules = new ArrayList<>();
                for (Map<String, Object> ruleData : rulesData) {
                    loadedRules.add(DependencyRule.builder()
                        .name((String) ruleData.get("name"))
                        .description((String) ruleData.get("description"))
                        .groupIdPattern((String) ruleData.get("group_id_pattern"))
                        .artifactIdPattern((String) ruleData.get("artifact_id_pattern"))
                        .severity((String) ruleData.get("severity"))
                        .suggestion((String) ruleData.get("suggestion"))
                        .build());
                }
                return loadedRules;
            }
        } catch (Exception e) {
            log.error("Failed to load dependency rules", e);
            return new ArrayList<>();
        }
    }

    public List<DependencyIssue> match(List<Dependency> dependencies) {
        List<DependencyIssue> issues = new ArrayList<>();

        for (Dependency dep : dependencies) {
            for (DependencyRule rule : rules) {
                if (matchesRule(dep, rule)) {
                    issues.add(DependencyIssue.builder()
                        .dependency(dep)
                        .rule(rule.getName())
                        .severity(rule.getSeverity())
                        .suggestion(rule.getSuggestion())
                        .build());
                }
            }
        }

        return issues;
    }

    private boolean matchesRule(Dependency dep, DependencyRule rule) {
        boolean groupMatch = dep.getGroupId() != null && 
            dep.getGroupId().matches(rule.getGroupIdPattern());
        boolean artifactMatch = dep.getArtifactId() != null && 
            dep.getArtifactId().matches(rule.getArtifactIdPattern());
        return groupMatch && artifactMatch;
    }

    @Data
    @lombok.Builder
    private static class DependencyRule {
        private String name;
        private String description;
        private String groupIdPattern;
        private String artifactIdPattern;
        private String severity;
        private String suggestion;
    }
}
