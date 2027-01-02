package java.util.concurrent;

import java.lang.Turn;
import java.util.concurrent.TimeoutException;

/** A place where two threads meet and give each other a value. */
public class Exchanger<V> {
  private static class Offer<V> {
    final V mine;
    V other;
    boolean met;

    Offer(V mine) {
      this.mine = mine;
    }
  }

  private Offer<V> waiting;

  private V meet(V value, double until) throws InterruptedException, TimeoutException {
    Turn.checkInterrupted(null);
    Offer<V> first = waiting;
    if (first != null) {
      waiting = null;
      first.other = value;
      first.met = true;
      return first.mine;
    }
    Offer<V> offer = new Offer<V>(value);
    waiting = offer;
    try {
      if (!Turn.waits(() -> offer.met, until)) throw new TimeoutException();
      return offer.other;
    } finally {
      if (waiting == offer) waiting = null;
    }
  }

  public V exchange(V value) throws InterruptedException {
    try {
      return meet(value, 0);
    } catch (TimeoutException e) {
      throw new Error(e);
    }
  }

  public V exchange(V value, long time, TimeUnit unit) throws InterruptedException, TimeoutException {
    return meet(value, unit.$end(time));
  }
}
