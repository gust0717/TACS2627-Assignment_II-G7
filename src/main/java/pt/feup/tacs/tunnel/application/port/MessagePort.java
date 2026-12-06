package pt.feup.tacs.tunnel.application.port;

/** A one-way message channel; its adapter provides the bounded delivery. */
@FunctionalInterface
public interface MessagePort<T> {

  void send(T message);
}
