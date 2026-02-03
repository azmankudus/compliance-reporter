package dev.antigravity.auditor;

import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ScreenshotService {

  private static final Logger logger = LoggerFactory.getLogger(ScreenshotService.class);
  private final File outputDir;

  public ScreenshotService() {
    this.outputDir = new File("screenshots");
    if (!outputDir.exists()) {
      outputDir.mkdirs();
    }
  }

  public void takeScreenshot(Node node, String descriptor) {
    Platform.runLater(() -> {
      Platform.runLater(() -> { // Double runLater to allow layout/render pass
        try {
          WritableImage image = node.snapshot(new SnapshotParameters(), null);

          String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
          String cleanDescriptor = descriptor.replaceAll("[^a-zA-Z0-9.-]", "_");
          String filename = String.format("audit_%s_%s.png", timestamp, cleanDescriptor);

          File file = new File(outputDir, filename);

          boolean success = ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", file);
          if (success) {
            logger.info("Screenshot saved: {} (Exists: {}, Size: {})", file.getAbsolutePath(), file.exists(),
                file.length());
          } else {
            logger.error("FAILED to save screenshot: {} (No writer found for 'png')", file.getAbsolutePath());
          }

        } catch (IOException e) {
          logger.error("Error saving screenshot", e);
        }
      });
    });
  }
}
