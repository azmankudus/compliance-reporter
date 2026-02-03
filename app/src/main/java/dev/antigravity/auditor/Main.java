package dev.antigravity.auditor;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import picocli.CommandLine;

public class Main extends Application {

  public static AuditConfig config;

  @Override
  public void start(Stage primaryStage) throws Exception {
    FXMLLoader loader = new FXMLLoader(getClass().getResource("/terminal.fxml"));
    Parent root = loader.load();

    if (config != null) {
      AuditorController controller = loader.getController();
      controller.configure(config);
    }

    primaryStage.setScene(new Scene(root, 1024, 768));
    primaryStage.show();
  }

  public static void main(String[] args) {
    config = new AuditConfig();
    new CommandLine(config).parseArgs(args);
    launch(args);
  }
}
