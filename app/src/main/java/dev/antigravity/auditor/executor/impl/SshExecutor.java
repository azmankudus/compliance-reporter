package dev.antigravity.auditor.executor.impl;

import dev.antigravity.auditor.executor.CommandExecutor;

import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.channel.ClientChannel;
import org.apache.sshd.client.session.ClientSession;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class SshExecutor implements CommandExecutor {

  private final SshClient client;
  private ClientSession session;
  private final Consumer<String> outputConsumer;
  private final String host;
  private final int port;
  private final String user;
  private final String password;

  public SshExecutor(Consumer<String> outputConsumer, String host, int port, String user, String password) {
    this.client = SshClient.setUpDefaultClient();
    this.client.start();
    this.outputConsumer = outputConsumer;
    this.host = host;
    this.port = port;
    this.user = user;
    this.password = password;
  }

  @Override
  public void connect() throws IOException {
    session = client.connect(user, host, port).verify(10, TimeUnit.SECONDS).getSession();
    session.addPasswordIdentity(password);
    session.auth().verify(10, TimeUnit.SECONDS);
  }

  @Override
  public void executeCommand(String command) throws IOException {
    if (session == null || !session.isOpen()) {
      throw new IllegalStateException("Not connected");
    }

    try (ClientChannel execChannel = session.createExecChannel(command)) {
      execChannel.setOut(new OutputStream() {
        @Override
        public void write(int b) throws IOException {
          outputConsumer.accept(String.valueOf((char) b));
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
          outputConsumer.accept(new String(b, off, len, StandardCharsets.UTF_8));
        }
      });
      execChannel.setErr(new OutputStream() {
        @Override
        public void write(int b) throws IOException {
          outputConsumer.accept(String.valueOf((char) b));
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
          outputConsumer.accept(new String(b, off, len, StandardCharsets.UTF_8));
        }
      });

      execChannel.open().verify(10, TimeUnit.SECONDS);

      // Wait for channel to close (blocking)
      execChannel.waitFor(java.util.Collections.singleton(org.apache.sshd.client.channel.ClientChannelEvent.CLOSED), 0);
    }
  }

  @Override
  public void close() throws Exception {
    // Channel closed per command
    if (session != null)
      session.close(false);
    if (client != null)
      client.stop();
  }
}
