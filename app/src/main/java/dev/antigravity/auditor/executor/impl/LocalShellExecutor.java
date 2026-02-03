package dev.antigravity.auditor.executor.impl;

import dev.antigravity.auditor.executor.CommandExecutor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.function.Consumer;

public class LocalShellExecutor implements CommandExecutor {

  private static final Logger logger = LoggerFactory.getLogger(LocalShellExecutor.class);

  private final Consumer<String> outputConsumer;
  private Process currentProcess;

  public LocalShellExecutor(Consumer<String> outputConsumer) {
    this.outputConsumer = outputConsumer;
  }

  @Override
  public void connect() throws IOException {
    logger.info("Local shell session (simulated via ProcessBuilder per command for now)");
  }

  @Override
  public void executeCommand(String command) throws IOException {
    // For simple execution, we run a new process per command or shell -c
    // To behave like a shell session (stateful), we would need a persistent
    // process.
    // For a simple audit, running 'bash -c command' is easier but state (cd) won't
    // persist.
    // If user wants 'cd' to work, we need a persistent shell.

    // Let's listen to the Prompt and try persistent shell if possible, or just
    // single commands.
    // Given 'pwd' is in the sample, let's try single command first, but note 'cd'
    // won't persist.
    // The user verified sample has 'pwd', but no 'cd'.

    ProcessBuilder pb = new ProcessBuilder("bash", "-c", command);
    pb.redirectErrorStream(true);
    currentProcess = pb.start();

    try (BufferedReader reader = new BufferedReader(new InputStreamReader(currentProcess.getInputStream()))) {
      String line;
      while ((line = reader.readLine()) != null) {
        outputConsumer.accept(line + "\n");
      }
    } catch (IOException e) {
      logger.error("Error reading output: {}", e.getMessage());
    }
  }

  @Override
  public void close() throws Exception {
    if (currentProcess != null && currentProcess.isAlive()) {
      currentProcess.destroy();
    }
  }
}
