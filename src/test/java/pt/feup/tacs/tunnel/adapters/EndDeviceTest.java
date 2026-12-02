package pt.feup.tacs.tunnel.adapters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import pt.feup.tacs.tunnel.application.actor.ActorId;
import pt.feup.tacs.tunnel.application.actor.ActorObserver;
import pt.feup.tacs.tunnel.application.actor.ActorRef;
import pt.feup.tacs.tunnel.application.actor.ActorSystem;
import pt.feup.tacs.tunnel.application.actor.ActorSystemConfig;
import pt.feup.tacs.tunnel.domain.DeviceMessage;
import pt.feup.tacs.tunnel.domain.EndControllerMessage;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

// Verifies: T7-T12
class EndDeviceTest {

  private static final ActorId<DeviceMessage> DEVICE_A = new ActorId<>("DeviceA");
  private static final Duration DELIVERY_LIMIT = Duration.ofSeconds(5);

  @Test
  void acceptsVehiclesOnlyWhenGreenAndWaiting() throws InterruptedException {
    BlockingQueue<EndControllerMessage> controller = new LinkedBlockingQueue<>();
    EventLog events = new EventLog(1);
    ActorSystem actors = new ActorSystem(ActorSystemConfig.DEFAULT, events);
    try {
      ActorRef<DeviceMessage> device =
          actors.spawn(
              DEVICE_A, new EndDevice(LaneCoordinator.Direction.A, controller::add, events));
      device.tell(new DeviceMessage.Arrive(LaneCoordinator.Direction.A));
      device.tell(new DeviceMessage.Enter(LaneCoordinator.Direction.A));
      device.tell(
          new DeviceMessage.SetSignal(LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED));
      device.tell(
          new DeviceMessage.SetSignal(LaneCoordinator.Direction.A, LaneCoordinator.Signal.GREEN));
      device.tell(new DeviceMessage.Enter(LaneCoordinator.Direction.A));
      device.tell(new DeviceMessage.Enter(LaneCoordinator.Direction.A));
      device.tell(
          new DeviceMessage.SetSignal(LaneCoordinator.Direction.A, LaneCoordinator.Signal.GREEN));
      device.tell(new DeviceMessage.Exit(LaneCoordinator.Direction.B));
      device.tell(
          new DeviceMessage.SetSignal(LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED));

      assertEquals(
          List.of(
              new EndControllerMessage.Waiting(LaneCoordinator.Direction.A),
              new EndControllerMessage.LightSet(
                  LaneCoordinator.Direction.A, LaneCoordinator.Signal.GREEN),
              new EndControllerMessage.Entered(LaneCoordinator.Direction.A),
              new EndControllerMessage.Exited(LaneCoordinator.Direction.B),
              new EndControllerMessage.LightSet(
                  LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED)),
          receive(controller, 5),
          "red and unmatched entries and repeated signal commands produce no event");
    } finally {
      actors.stop();
    }
  }

  @Test
  void rejectsAnArrivalForTheOtherDirection() throws InterruptedException {
    BlockingQueue<Throwable> crashes = new LinkedBlockingQueue<>();
    ActorObserver observer =
        new ActorObserver() {
          @Override
          public void crashed(String actor, Throwable problem) {
            crashes.add(problem);
          }
        };
    ActorSystem actors = new ActorSystem(ActorSystemConfig.DEFAULT, observer);
    try {
      actors
          .spawn(
              DEVICE_A,
              new EndDevice(LaneCoordinator.Direction.A, ignored -> {}, (actor, message) -> {}))
          .tell(new DeviceMessage.Arrive(LaneCoordinator.Direction.B));
      Throwable problem = crashes.poll(DELIVERY_LIMIT.toMillis(), TimeUnit.MILLISECONDS);

      assertTrue(
          problem instanceof IllegalArgumentException,
          "a misrouted direction crashes the device actor");
    } finally {
      actors.stop();
    }
  }

  @Test
  void rejectsAnExitAtTheWrongEnd() throws InterruptedException {
    BlockingQueue<Throwable> crashes = new LinkedBlockingQueue<>();
    ActorObserver observer =
        new ActorObserver() {
          @Override
          public void crashed(String actor, Throwable problem) {
            crashes.add(problem);
          }
        };
    ActorSystem actors = new ActorSystem(ActorSystemConfig.DEFAULT, observer);
    try {
      actors
          .spawn(
              DEVICE_A,
              new EndDevice(LaneCoordinator.Direction.A, ignored -> {}, (actor, message) -> {}))
          .tell(new DeviceMessage.Exit(LaneCoordinator.Direction.A));
      Throwable problem = crashes.poll(DELIVERY_LIMIT.toMillis(), TimeUnit.MILLISECONDS);

      assertTrue(
          problem instanceof IllegalArgumentException,
          "an exit from the wrong direction crashes the device actor");
    } finally {
      actors.stop();
    }
  }

  private static <T> List<T> receive(BlockingQueue<T> messages, int count)
      throws InterruptedException {
    List<T> received = new ArrayList<>();
    for (int index = 0; index < count; index++) {
      received.add(messages.poll(DELIVERY_LIMIT.toMillis(), TimeUnit.MILLISECONDS));
    }
    return received;
  }
}
