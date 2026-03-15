package com.xinchuang.analyzer.dependency;

import com.xinchuang.analyzer.dependency.model.Dependency;
import com.xinchuang.analyzer.dependency.model.PomAnalysisResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.maven.model.Model;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;
import org.codehaus.plexus.util.xml.pull.XmlPullParserException;
import org.springframework.stereotype.Component;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Component
@Slf4j
public class MavenParser {

    public PomAnalysisResult parsePom(Path pomPath) {
        try {
            MavenXpp3Reader reader = new MavenXpp3Reader();
            Model model = reader.read(new FileReader(pomPath.toFile()));

            List<Dependency> dependencies = model.getDependencies().stream()
                .map(d -> Dependency.builder()
                    .groupId(d.getGroupId())
                    .artifactId(d.getArtifactId())
                    .version(d.getVersion())
                    .scope(d.getScope())
                    .build())
                .toList();

            return PomAnalysisResult.builder()
                .groupId(model.getGroupId())
                .artifactId(model.getArtifactId())
                .version(model.getVersion())
                .dependencies(dependencies)
                .build();

        } catch (IOException | XmlPullParserException e) {
            log.error("Failed to parse pom.xml: {}", pomPath, e);
            throw new RuntimeException("POM 解析失败", e);
        }
    }
}
