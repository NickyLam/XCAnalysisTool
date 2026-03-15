package com.xinchuang.service;

import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

@Service
@Slf4j
public class GitService {

    public Path cloneRepository(String gitUrl, Path targetDir) {
        try {
            if (targetDir.toFile().exists()) {
                deleteDirectory(targetDir.toFile());
            }

            log.info("Cloning Git repository: {} to {}", gitUrl, targetDir);

            Git.cloneRepository()
                .setURI(gitUrl)
                .setDirectory(targetDir.toFile())
                .setCloneAllBranches(true)
                .setTimeout(300)
                .call();

            log.info("Git repository cloned successfully");
            return targetDir;
        } catch (GitAPIException | IOException e) {
            log.error("Git clone failed", e);
            throw new RuntimeException("Git 仓库克隆失败：" + e.getMessage(), e);
        }
    }

    private void deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            directory.delete();
        }
    }
}
