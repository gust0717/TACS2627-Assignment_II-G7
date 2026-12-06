package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.List;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Direction;
import pt.feup.tacs.tunnel.launcher.Config;

/**
 * Steps of the feature files (TEST.md 3.3): Gherkin gives the inputs and the passing of time, the
 * whole-log checks test P1 and P2, and tracecheck compares the log with its expected log.
 */
public class ScenarioSteps {

  /** How late a bounded line may be (TEST.md 3.4, tracecheck's default). */
  static final Duration SLACK = Duration.ofMillis(500);

  private static final String FEATURE_SUFFIX = ".feature";
  private static final Path ACTUALS = Path.of("target", "scenarios");

  private String feature;
  private String runName;
  private ScenarioRun run;

  /** Names the run after its feature and the line of its scenario (or outline row). */
  @Before
  public void nameTheRun(Scenario scenario) {
    String path = scenario.getUri().getPath();
    String file = path.substring(path.lastIndexOf('/') + 1);
    feature = file.substring(0, file.length() - FEATURE_SUFFIX.length());
    runName = feature + "-L" + scenario.getLine();
  }

  @After
  public void stopTheSystem() throws IOException {
    if (run != null) {
      run.stopIfRunning();
    }
  }

  @Given("the system is started")
  public void theSystemIsStarted() {
    run = new ScenarioRun(ACTUALS.resolve(runName + ".actual.txt"));
  }

  /** `driver A arrives`, or `drivers A and B arrive together` (no wait: the requests race). */
  @When("^(?:driver ([AB]) arrives|drivers ([AB]) and ([AB]) arrive together)$")
  public void driversArrive(String alone, String first, String second) {
    if (alone != null) {
      run.input(system -> system.arrive(Direction.valueOf(alone)));
    } else {
      run.input(
          system -> {
            system.arrive(Direction.valueOf(first));
            system.arrive(Direction.valueOf(second));
          });
    }
  }

  @When("^a vehicle enters from ([AB])$")
  public void aVehicleEnters(String end) {
    run.input(system -> system.enter(Direction.valueOf(end)));
  }

  @When("^a vehicle from ([AB]) exits$")
  public void aVehicleExits(String from) {
    run.input(system -> system.exit(Direction.valueOf(from)));
  }

  @When("^the light at ([AB]) turns green$")
  public void theLightTurnsGreen(String end) throws InterruptedException {
    String green = "Out(Device" + end + ", Green(" + end + "))";
    assertTrue(
        run.awaitLine(green, Config.GREEN_RESPONSE_LIMIT),
        green + " not logged within GREEN_RESPONSE_LIMIT of the last input");
  }

  @When("^the system waits (.+)$")
  public void theSystemWaits(String duration) throws InterruptedException {
    run.await(Durations.parse(duration));
  }

  /** The whole-log checks of TEST.md 3.3; the first `Then` stops the system. */
  @Then("^(P1|P2) holds$")
  public void propertyHolds(String property) throws IOException {
    List<String> violations =
        "P1".equals(property)
            ? LogProperties.p1Violations(run.stoppedLog(), Config.ALL_RED_CLEARANCE)
            : LogProperties.p2Violations(run.stoppedLog(), Config.GREEN_RESPONSE_LIMIT, SLACK);
    assertTrue(
        violations.isEmpty(), property + " broken in " + run.actualLog() + ": " + violations);
  }

  @Then("the log matches the expected log")
  public void theLogMatchesTheExpectedLog() throws IOException, InterruptedException {
    // TEST.md 3.1: a Crash line fails every scenario, since a "..." could hide it from tracecheck.
    List<String> crashes = LogProperties.crashes(run.stoppedLog());
    assertTrue(crashes.isEmpty(), "crash in " + run.actualLog() + ": " + crashes);
    Tracecheck.Result result =
        Tracecheck.check(Path.of("scenarios", feature + ".expected.txt"), run.actualLog(), SLACK);
    // Kept even when it matches, so that a race's runs show which alternative each matched.
    Files.writeString(
        ACTUALS.resolve(runName + ".tracecheck.txt"), result.output(), StandardCharsets.UTF_8);
    assertTrue(result.matched(), result.output());
  }
}
