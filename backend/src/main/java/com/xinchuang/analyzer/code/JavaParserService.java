package com.xinchuang.analyzer.code;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@Slf4j
public class JavaParserService {

    private final JavaParser javaParser;

    public JavaParserService() {
        ParserConfiguration config = new ParserConfiguration();
        config.setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_17);
        config.setStoreTokens(true);
        this.javaParser = new JavaParser(config);
    }

    public ParseResult<CompilationUnit> parseFile(Path javaFile) {
        try {
            String content = Files.readString(javaFile);
            return javaParser.parse(content);
        } catch (IOException e) {
            log.error("Failed to read Java file: {}", javaFile, e);
            throw new RuntimeException("Java 文件读取失败", e);
        }
    }

    public ParseResult<CompilationUnit> parseContent(String content) {
        return javaParser.parse(content);
    }
}
