package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Direction;
import pt.feup.tacs.tunnel.launcher.Config;
import pt.feup.tacs.tunnel.launcher.Launcher;
import pt.feup.tacs.tunnel.launcher.TunnelRun;

/**
 * Steps of the feature files (TEST.md 3.3): Gherkin gives the inputs and the passing of time, the
 * whole-log checks test P1 and P2, and tracecheck compares the log with its expected log.
 */
public class ScenarioSteps {

  /** How much faster than real time the scenarios run (TEST.md 3.4). */
  static final int SPEED_FACTOR = 10;

  /** How late a bounded line may be (TEST.md 3.4, tracecheck's default). */
  static final Duration SLACK = Duration.ofMillis(500);

  private static final String FEATURE_SUFFIX = ".feature";
  private static final Path ACTUALS = Path.of("target", "scenarios");
  private static final Duration POLL = Duration.ofMillis(5);
  private static String python;

  private final List<String> live = new CopyOnWriteArrayList<>();
  private String name;
  private TunnelRun run;
  private int lastInput;
  private List<LogProperties.Event> log;

  @Before
  public void rememberScenarioName(Scenario scenario) {
    String path = scenario.getUri().getPath();
    String file = path.substring(path.lastIndexOf('/') + 1);
    name = file.substring(0, file.length() - FEATURE_SUFFIX.length());
  }

  /** Stops a run that a failed step left going, so that no thread outlives its scenario. */
  @After
  public void stopTheSystem() throws IOException {
    if (run != null && log == null) {
      run.stop();
    }
  }

  @Given("the system is started")
  public void theSystemIsStarted() {
    run = Launcher.startSystem(new Config(actualLog(), SPEED_FACTOR), live::add);
  }

  @When("^driver ([AB]) arrives$")
  public void driverArrives(String end) {
    lastInput = live.size();
    run.arrive(Direction.valueOf(end));
  }

  @When("^drivers ([AB]) and ([AB]) arrive together$")
  public void driversArriveTogether(String first, String second) {
    lastInput = live.size();
    run.arrive(Direction.valueOf(first));
    run.arrive(Direction.valueOf(second));
  }

  @When("^a vehicle enters from ([AB])$")
  public void aVehicleEnters(String end) {
    lastInput = live.size();
    run.enter(Direction.valueOf(end));
  }

  @When("^a vehicle from ([AB]) exits$")
  public void aVehicleExits(String from) {
    lastInput = live.size();
    run.exit(Direction.valueOf(from));
  }

  @When("^the light at ([AB]) turns green$")
  public void theLightTurnsGreen(String end) throws InterruptedException {
    String green = "Out(Device" + end + ", Green(" + end + "))";
    long deadline = System.nanoTime() + scaled(Durations.parse("GREEN_RESPONSE_LIMIT")).toNanos();
    while (live.subList(lastInput, live.size()).stream()
        .noneMatch(line -> line.startsWith(green))) {
      if (System.nanoTime() - deadline > 0) {
        fail(green + " not logged within GREEN_RESPONSE_LIMIT of the last input");
      }
      Thread.sleep(POLL.toMillis());
    }
  }

  @When("^the system waits (.+)$")
  public void theSystemWaits(String duration) throws InterruptedException {
    Thread.sleep(scaled(Durations.parse(duration)).toMillis());
  }

  @Then("P1 holds")
  public void p1Holds() throws IOException {
    List<String> violations = LogProperties.p1Violations(stoppedLog(), Config.ALL_RED_CLEARANCE);
    assertTrue(violations.isEmpty(), "P1 broken in " + actualLog() + ": " + violations);
  }

  @Then("P2 holds")
  public void p2Holds() throws IOException {
    List<String> violations =
        LogProperties.p2Violations(stoppedLog(), Config.GREEN_RESPONSE_LIMIT, SLACK);
    assertTrue(violations.isEmpty(), "P2 broken in " + actualLog() + ": " + violations);
  }

  @Then("the log matches the expected log")
  public void theLogMatchesTheExpectedLog() throws IOException, InterruptedException {
    // TEST.md 3.1: a Crash line fails every scenario, since a "..." could hide it from tracecheck.
    List<String> crashes = LogProperties.crashes(stoppedLog());
    assertTrue(crashes.isEmpty(), "crash in " + actualLog() + ": " + crashes);
    Process tracecheck =
        new ProcessBuilder(
                python(),
                "tracecheck/tracecheck.py",
                "--slack",
                Long.toString(SLACK.toMillis()),
                "scenarios/" + name + ".expected.txt",
                actualLog().toString())
            .redirectErrorStream(true)
            .start();
    String output = new String(tracecheck.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    int exit = tracecheck.waitFor();
    // Printed even when it matches, so that a race's runs show which alternative each matched.
    System.out.print(output);
    assertEquals(0, exit, output);
  }

  /** Stops the run, the first time it is asked, and returns its whole log. */
  private List<LogProperties.Event> stoppedLog() throws IOException {
    if (log == null) {
      run.stop();
      log = LogProperties.parse(Files.readAllLines(actualLog(), StandardCharsets.UTF_8));
    }
    return log;
  }

  private Path actualLog() {
    return ACTUALS.resolve(name + ".actual.txt");
  }

  private static Duration scaled(Duration realSystemTime) {
    return realSystemTime.dividedBy(SPEED_FACTOR);
  }

  /** The first of python3, python and py that runs Python 3 (python3 is missing on Windows). */
  private static synchronized String python() throws IOException, InterruptedException {
    if (python == null) {
      List<String> tried = new ArrayList<>();
      for (String candidate : List.of("python3", "python", "py")) {
        if (isPython3(candidate, tried)) {
          python = candidate;
          return python;
        }
      }
      throw new IOException("tracecheck needs Python 3.8 or later; tried " + tried);
    }
    return python;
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
