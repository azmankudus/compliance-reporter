package dev.antigravity.auditor.executor;

import java.io.IOException;

public interface CommandExecutor extends AutoCloseable {
  void connect() throws IOException;

  void executeCommand(String command) throws IOException;
}
