package dev.antigravity.auditor;

import picocli.CommandLine.Option;
import java.io.File;

public class AuditConfig {

  @Option(names = { "-h", "--host" }, description = "SSH Host (e.g. 192.168.1.1:22)")
  public String host;

  @Option(names = { "-p", "--port" }, description = "SSH Port", defaultValue = "22")
  public int port;

  @Option(names = { "-u", "--username" }, description = "SSH Username")
  public String username;

  @Option(names = { "-w", "--password" }, description = "SSH/WinRM Password")
  public String password;

  @Option(names = { "--protocol" }, description = "Protocol (ssh, winrm)", defaultValue = "ssh")
  public String protocol = "ssh";

  @Option(names = { "-s", "--script" }, description = "Path to script file")
  public File scriptFile;

  @Option(names = { "-c", "--command" }, description = "Single command to execute")
  public String command;

  public boolean isLocal() {
    return host == null || host.isEmpty();
  }
}
