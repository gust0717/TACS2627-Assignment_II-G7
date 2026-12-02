package pt.feup.tacs.tunnel.application.port;

/** Records an outgoing event before the actor sends its message. */
@FunctionalInterface
public interface EventRecorder {

  void out(String actor, Object message);
}
