package dev.antigravity.auditor.executor.impl;

import dev.antigravity.auditor.executor.CommandExecutor;
import io.cloudsoft.winrm4j.client.WinRmClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Writer;
import java.net.URL;
import java.util.function.Consumer;

public class WinRmExecutor implements CommandExecutor {

  private static final Logger logger = LoggerFactory.getLogger(WinRmExecutor.class);

  private final Consumer<String> outputConsumer;
  private final String host;
  private final int port;
  private final String username;
  private final String password;
  private WinRmClient client;

  public WinRmExecutor(Consumer<String> outputConsumer, String host, int port, String username, String password) {
    this.outputConsumer = outputConsumer;
    this.host = host;
    this.port = port;
    this.username = username;
    this.password = password;
  }

  @Override
  public void connect() throws IOException {
    logger.info("Preparing WinRM connection to {}:{}", host, port);
    try {
      // Build the endpoint URL
      // Default to http/wsman. configuring https requires more options in builder
      String protocol = "http";
      URL url = new URL(protocol, host, port, "/wsman");

      client = WinRmClient.builder(url)
          .credentials(username, password)
          .disableCertificateChecks(true)
          .build();

      outputConsumer.accept("WinRM Client ready for " + url + "\n");
    } catch (Exception e) {
      throw new IOException("Failed to initialize WinRM client", e);
    }
  }

  @Override
  public void executeCommand(String command) throws IOException {
    if (client == null) {
      throw new IllegalStateException("WinRmExecutor is not connected. Call connect() first.");
    }

    try {
      logger.debug("Executing WinRM command: {}", command);

      // Custom writers to pipe output to consumer
      try (Writer stdout = new ConsumerWriter(outputConsumer);
          Writer stderr = new ConsumerWriter(text -> outputConsumer.accept("STDERR: " + text))) {

        int exitCode = client.command(command, stdout, stderr);

        if (exitCode != 0) {
          logger.warn("WinRM command executed with non-zero exit code: {}", exitCode);
        }
      }

    } catch (Exception e) {
      logger.error("Error executing WinRM command", e);
      throw new IOException("WinRM execution failed", e);
    }
  }

  @Override
  public void close() throws Exception {
    if (client != null) {
      client.disconnect();
    }
    logger.debug("WinRmExecutor closed");
  }

  // Simple Writer implementation to bridge to Consumer
  private static class ConsumerWriter extends Writer {
    private final Consumer<String> consumer;

    public ConsumerWriter(Consumer<String> consumer) {
      this.consumer = consumer;
    }

    @Override
    public void write(char[] cbuf, int off, int len) throws IOException {
      if (len > 0) {
        consumer.accept(new String(cbuf, off, len));
      }
    }

    @Override
    public void flush() throws IOException {
      // no-op
    }

    @Override
    public void close() throws IOException {
      // no-op
    }
  }
}
