package pt.feup.tacs.tunnel.system;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Runs the provided tracecheck tool (tracecheck/README.md) on one actual log. */
final class Tracecheck {

  /** What tracecheck said, and whether the log matched. */
  record Result(boolean matched, String output) {}

  private static String found;

  private Tracecheck() {}

  static Result check(Path expected, Path actual, Duration slack)
      throws IOException, InterruptedException {
    Process process =
        new ProcessBuilder(
                interpreter(),
                "tracecheck/tracecheck.py",
                "--slack",
                Long.toString(slack.toMillis()),
                expected.toString(),
                actual.toString())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    return new Result(process.waitFor() == 0, output);
  }

  /** The first of python3, python and py that runs Python 3 (python3 is missing on Windows). */
  private static synchronized String interpreter() throws IOException, InterruptedException {
    if (found == null) {
      List<String> tried = new ArrayList<>();
      for (String candidate : List.of("python3", "python", "py")) {
        if (isPython3(candidate, tried)) {
          found = candidate;
          return found;
        }
      }
      throw new IOException("tracecheck needs Python 3.8 or later; tried " + tried);
    }
    return found;
  }

  private static boolean isPython3(String command, List<String> tried) throws InterruptedException {
    try {
      Process process = new ProcessBuilder(command, "--version").redirectErrorStream(true).start();
      String version = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      boolean ok = process.waitFor() == 0 && version.startsWith("Python 3");
      tried.add(command + ": " + version.strip());
      return ok;
    } catch (IOException e) {
      tried.add(command + ": " + e.getMessage());
      return false;
    }
  }
}
