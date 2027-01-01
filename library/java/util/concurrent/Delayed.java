package java.util.concurrent;

/** Something whose time comes. */
public interface Delayed extends Comparable<Delayed> {
  long getDelay(TimeUnit unit);
}
