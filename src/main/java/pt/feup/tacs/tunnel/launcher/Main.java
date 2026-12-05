package pt.feup.tacs.tunnel.launcher;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Reader;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

/** The interactive command-line entry point. */
public final class Main {

  private static final String ARRIVE_COMMAND = "arrive";
  private static final String ENTER_COMMAND = "enter";
  private static final String EXIT_COMMAND = "exit";
  private static final String HELP_COMMAND = "help";
  private static final String QUIT_COMMAND = "quit";
  private static final int COMMAND_ONLY_ARGUMENT_COUNT = 1;
  private static final int COMMAND_DIRECTION_ARGUMENT_COUNT = 2;
  private static final String USAGE = "Usage: arrive A|B, enter A|B, exit A|B, help, or quit";
  private static final String HELP =
      "Commands:\n"
          + "  "
          + ARRIVE_COMMAND
          + " A|B  - register a waiting vehicle\n"
          + "  "
          + ENTER_COMMAND
          + " A|B   - report that a vehicle entered from that end\n"
          + "  "
          + EXIT_COMMAND
          + " A|B    - report that a vehicle from that direction exited\n"
          + "  "
          + HELP_COMMAND
          + "       - show these commands\n"
          + "  "
          + QUIT_COMMAND
          + "       - stop the simulation and write the event log";

  private Main() {}

  /**
   * Starts the simulation with its default configuration and reads driver commands from standard
   * input until {@code quit} or end-of-file.
   *
   * @param args ignored
   * @throws IOException if reading input or writing the event log fails
   */
  public static void main(String[] args) throws IOException {
    run(new InputStreamReader(System.in, UTF_8), System.out, Config.defaults());
  }

  static void run(Reader source, PrintStream output, Config config) throws IOException {
    Objects.requireNonNull(source, "source");
    Objects.requireNonNull(output, "output");
    Objects.requireNonNull(config, "config");
    BufferedReader input = new BufferedReader(source);

    try (TunnelRun tunnel = Launcher.startSystem(config, output::println)) {
      output.println("Tunnel simulation started. Type 'help' for commands.");
      String line;
      while (true) {
        output.print("tunnel> ");
        output.flush();
        line = input.readLine();
        if (line == null || process(line, tunnel, output)) {
          break;
        }
      }
    }

    output.println("Simulation stopped. Event log: " + config.eventLog());
  }

  private static boolean process(String line, TunnelRun tunnel, PrintStream output) {
    if (line.isBlank()) {
      invalid(output, "enter a command");
      return false;
    }

    String[] tokens = line.strip().split("\\s+");
    String command = tokens[0].toLowerCase(Locale.ROOT);
    switch (command) {
      case HELP_COMMAND -> {
        if (tokens.length == COMMAND_ONLY_ARGUMENT_COUNT) {
          output.println(HELP);
        } else {
          invalid(output, USAGE);
        }
      }
      case QUIT_COMMAND -> {
        if (tokens.length == COMMAND_ONLY_ARGUMENT_COUNT) {
          return true;
        }
        invalid(output, USAGE);
      }
      case ARRIVE_COMMAND, ENTER_COMMAND, EXIT_COMMAND -> send(command, tokens, tunnel, output);
      default -> {
        output.println("Unknown command: " + tokens[0]);
        invalid(output, USAGE);
      }
    }
    return false;
  }

  private static void send(String command, String[] tokens, TunnelRun tunnel, PrintStream output) {
    if (tokens.length != COMMAND_DIRECTION_ARGUMENT_COUNT) {
      invalid(output, USAGE);
      return;
    }

    Optional<LaneCoordinator.Direction> direction = parseDirection(tokens[1]);
    if (direction.isEmpty()) {
      invalid(output, "direction must be A or B");
      return;
    }

    LaneCoordinator.Direction requestedDirection = direction.orElseThrow();
    if (ARRIVE_COMMAND.equals(command)) {
      tunnel.arrive(requestedDirection);
    } else if (ENTER_COMMAND.equals(command)) {
      tunnel.enter(requestedDirection);
    } else {
      tunnel.exit(requestedDirection);
    }
    output.println("Sent " + command + " " + requestedDirection + ".");
  }

  private static Optional<LaneCoordinator.Direction> parseDirection(String value) {
    return switch (value.toUpperCase(Locale.ROOT)) {
      case "A" -> Optional.of(LaneCoordinator.Direction.A);
      case "B" -> Optional.of(LaneCoordinator.Direction.B);
      default -> Optional.empty();
    };
  }

  private static void invalid(PrintStream output, String reason) {
    output.println("Error: " + reason);
    output.println(USAGE);
  }
}
