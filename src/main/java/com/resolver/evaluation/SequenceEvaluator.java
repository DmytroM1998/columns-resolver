package com.resolver.evaluation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;

/**
 * Usage:
 * 1. Place one or more text files (stacks_rng_%d.txt) with noted Columns stack sequence into "evaluation" folder.
 * 2. Launch com.resolver.evaluation.SequenceEvaluator.main
 * They get sorted into different folders according to the quantity of stacks consisted of 3 identical blocks.
 */
public class SequenceEvaluator {

  public static void main(String[] args) {
    Path validationDir = Paths.get("evaluation");
    if (!Files.exists(validationDir) || !Files.isDirectory(validationDir)) {
      System.err.println("Validation directory does not exist or is not a directory.");
      return;
    }

    FileAnalyzer analyzer = new FileAnalyzer();

    try (Stream<Path> paths = Files.list(validationDir)) {
      paths.filter(Files::isRegularFile)
          .forEach(file -> {
            try {
              EvaluationCategory category = analyzer.analyze(file);
              
              Path targetDir = Paths.get(category.getFolderPath());
              if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
              }

              Path targetFile = targetDir.resolve(file.getFileName());
              Files.move(file, targetFile, StandardCopyOption.REPLACE_EXISTING);
              System.out.println("Moved " + file.getFileName() + " to " + category.getFolderPath());
            } catch (IOException e) {
              System.err.println("Error processing file: " + file.getFileName());
              e.printStackTrace();
            }
          });
    } catch (IOException e) {
      System.err.println("Error reading 'evaluation' directory.");
      e.printStackTrace();
    }
  }
}
