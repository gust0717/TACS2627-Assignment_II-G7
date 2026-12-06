package pt.feup.tacs.tunnel.launcher;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Verifies: D17, D18
class MainTest {

  private static final int SPEED_FACTOR = 10;
  private static final int LIVE_EVENT_TIMEOUT_SECONDS = 5;
  private static final String LIVE_ARRIVAL_COMMAND = "arrive A\n";
  private static final String LIVE_QUIT_COMMAND = "quit\n";
  private static final String GREEN_OUTPUT = "Out(DeviceA, Green(A))";

  @TempDir Path directory;

  @Test
  void runsCommandsReportsInvalidInputAndStopsOnQuit() throws IOException {
    Path log = directory.resolve("events.log");
    ByteArrayOutputStream transcript = new ByteArrayOutputStream();
    String commands = "\nhelp\narrive a\nenter B\nexit A\narrive C\nunknown\nquit\narrive B\n";
    try (PrintStream output = new PrintStream(transcript, true, UTF_8)) {
      Main.run(new StringReader(commands), output, new Config(log, SPEED_FACTOR));
    }

    List<String> driverEvents =
        Files.readAllLines(log, UTF_8).stream()
            .filter(line -> line.startsWith("Out(Driver, "))
            .map(line -> line.substring(0, line.indexOf("  # ")))
            .toList();
    String output = transcript.toString(UTF_8);
    assertTrue(
        driverEvents.equals(
                List.of("Out(Driver, Arrive(A))", "Out(Driver, Enter(B))", "Out(Driver, Exit(A))"))
            && output.contains("Commands:")
            && output.contains("Error: enter a command")
            && output.contains("Error: direction must be A or B")
            && output.contains("Unknown command: unknown")
            && output.contains("Simulation stopped. Event log: " + log),
        "commands are dispatched, invalid input is reported, and quit stops the run: " + output);
  }

  @Test
  void endOfFileStopsTheRunAndWritesAnEmptyLog() throws IOException {
    Path log = directory.resolve("eof/events.log");
    ByteArrayOutputStream transcript = new ByteArrayOutputStream();
    try (PrintStream output = new PrintStream(transcript, true, UTF_8)) {
      Main.run(new StringReader(""), output, new Config(log, SPEED_FACTOR));
    }

    assertTrue(
        Files.exists(log)
            && Files.readString(log, UTF_8).isEmpty()
            && transcript.toString(UTF_8).contains("Simulation stopped."),
        "end-of-file also stops the run and creates the log");
  }

  // Verifies: D18
  @Test
  void printsLiveSignalEventsBeforeStopping() throws IOException {
    Path log = directory.resolve("live/events.log");
    ByteArrayOutputStream transcript = new ByteArrayOutputStream();
    CountDownLatch greenOutput = new CountDownLatch(1);
    try (PrintStream output =
            new PrintStream(transcript, true, UTF_8) {
              @Override
              public void println(String value) {
                super.println(value);
                if (value.contains(GREEN_OUTPUT)) {
                  greenOutput.countDown();
                }
              }
            };
        Reader input = new GreenSignalReader(greenOutput)) {
      Main.run(input, output, new Config(log, SPEED_FACTOR));
    }

    assertTrue(
        transcript.toString(UTF_8).contains(GREEN_OUTPUT),
        "the simulated light change is printed while the CLI is running");
  }

  private static final class GreenSignalReader extends Reader {

    private final CountDownLatch greenOutput;
    private String pending = LIVE_ARRIVAL_COMMAND;
    private int position;

    private GreenSignalReader(CountDownLatch greenOutput) {
      this.greenOutput = greenOutput;
    }

    @Override
    public int read(char[] buffer, int offset, int length) throws IOException {
      if (position == pending.length() && !advance()) {
        return -1;
      }

      int count = Math.min(length, pending.length() - position);
      pending.getChars(position, position + count, buffer, offset);
      position += count;
      return count;
    }

    @Override
    public void close() {}

    private boolean advance() throws IOException {
      if (!LIVE_ARRIVAL_COMMAND.equals(pending)) {
        return false;
      }

      try {
        if (!greenOutput.await(LIVE_EVENT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
          throw new IOException("timed out waiting for the green signal event");
        }
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
        throw new IOException("interrupted while waiting for the green signal event", exception);
      }
      pending = LIVE_QUIT_COMMAND;
      position = 0;
      return true;
    }
  }
}
