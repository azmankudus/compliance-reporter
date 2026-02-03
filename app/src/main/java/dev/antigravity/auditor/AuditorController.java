package dev.antigravity.auditor;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import dev.antigravity.auditor.executor.CommandExecutor;
import dev.antigravity.auditor.executor.impl.LocalShellExecutor;
import dev.antigravity.auditor.executor.impl.SshExecutor;
import dev.antigravity.auditor.executor.impl.WinRmExecutor;

public class AuditorController {

  private static final Logger logger = LoggerFactory.getLogger(AuditorController.class);

  @FXML
  private TextArea terminalOutput;

  @FXML
  private VBox terminalContainer;

  private final ExecutorService executor = Executors.newSingleThreadExecutor();
  private ScreenshotService screenshotService;

  public void configure(AuditConfig config) {
    logger.info("Configuring auditor with: {}", config);
    if (config.command == null && config.scriptFile == null) {
      logger.warn("No command or script provided.");
      return;
    }
    startAudit(config);
  }

  private void startAudit(AuditConfig config) {
    List<String> commands;
    if (config.scriptFile != null) {
      try {
        String content = java.nio.file.Files.readString(config.scriptFile.toPath());
        commands = Arrays.asList(content.split("\\n"));
      } catch (java.io.IOException e) {
        logger.error("Error reading script file: {}", config.scriptFile, e);
        return;
      }
    } else {
      commands = Arrays.asList(config.command);
    }

    screenshotService = new ScreenshotService();

    executor.submit(() -> {
      try (CommandExecutor cmdExecutor = createExecutor(config)) {
        Platform.runLater(() -> terminalOutput.appendText("Starting audit...\n"));
        cmdExecutor.connect();

        for (String cmd : commands) {
          if (cmd.trim().isEmpty())
            continue;

          // 1. Clear Terminal
          Platform.runLater(() -> {
            terminalOutput.setText("");
            terminalOutput.setScrollTop(0);
            logger.debug("Terminal Cleared");
          });

          // 2. Pre-Command Metadata
          String preMetaData = getMetadataCommands(config, true);
          cmdExecutor.executeCommand(preMetaData);

          Platform.runLater(() -> terminalOutput.appendText("\n\n")); // Blank line

          // 3. Command Execution
          Platform.runLater(() -> terminalOutput.appendText("$ " + cmd + "\n"));
          cmdExecutor.executeCommand(cmd);

          // 4. Post-Command Metadata
          String postMetaData = getMetadataCommands(config, false);
          Platform.runLater(() -> terminalOutput.appendText("\n"));
          cmdExecutor.executeCommand(postMetaData);

          // 5. Screenshot
          screenshotService.takeScreenshot(terminalContainer, "cmd_" + cmd.trim().split(" ")[0]);
        }

        Platform.runLater(() -> {
          new Thread(() -> {
            try {
              Thread.sleep(2000); // Keep exit delay for visual confirmation
            } catch (Exception ignored) {
            }
            logger.info("Audit completed. Exiting.");
            Platform.exit();
            System.exit(0);
          }).start();
        });

      } catch (Exception e) {
        logger.error("Audit execution failed", e);
        Platform.runLater(() -> terminalOutput.appendText("\nError: " + e.getMessage() + "\n"));
      }
    });
  }

  private CommandExecutor createExecutor(AuditConfig config) {
    if (config.isLocal()) {
      return new LocalShellExecutor(text -> Platform.runLater(() -> terminalOutput.appendText(text)));
    } else if ("winrm".equalsIgnoreCase(config.protocol)) {
      WinRmExecutor winrm = new WinRmExecutor(
          text -> Platform.runLater(() -> terminalOutput.appendText(text)),
          config.host, config.port, config.username, config.password);
      try {
        winrm.connect();
      } catch (java.io.IOException e) {
        throw new RuntimeException(e);
      }
      return winrm;
    } else {
      SshExecutor ssh = new SshExecutor(
          text -> Platform.runLater(() -> terminalOutput.appendText(text)),
          config.host, config.port, config.username, config.password);
      try {
        ssh.connect();
      } catch (java.io.IOException e) {
        // Log handled by caller or runtime exception
        throw new RuntimeException(e);
      }
      return ssh;
    }
  }

  private String getMetadataCommands(AuditConfig config, boolean isPre) {
    String os = System.getProperty("os.name").toLowerCase();
    boolean isWindowsLocal = config.isLocal() && os.contains("win");
    boolean isWinRm = "winrm".equalsIgnoreCase(config.protocol);

    // Assume Windows syntax for Local Windows or WinRM (which targets Windows)
    boolean useWindowsSyntax = isWindowsLocal || isWinRm;

    if (useWindowsSyntax) {
      if (isPre) {
        return "echo %DATE% %TIME% && hostname && whoami";
      } else {
        return "echo %DATE% %TIME%";
      }
    } else {
      // Linux/Mac/SSH (assuming Linux remote)
      if (isPre) {
        return "date; hostname; whoami";
      } else {
        return "date";
      }
    }
  }
}
