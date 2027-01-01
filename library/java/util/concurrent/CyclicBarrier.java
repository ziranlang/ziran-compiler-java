package java.util.concurrent;

import java.lang.Turn;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.TimeoutException;

/** Threads wait here for each other, again and again. */
public class CyclicBarrier {
  private final int parties;
  private final Runnable action;
  private int count, generation;
  private int broken = -1;

  public CyclicBarrier(int parties) {
    this(parties, null);
  }

  public CyclicBarrier(int parties, Runnable action) {
    if (parties <= 0) throw new IllegalArgumentException();
    this.parties = parties;
    this.action = action;
  }

  private int arrive(double until, boolean limited) throws InterruptedException, BrokenBarrierException,
      TimeoutException {
    if (isBroken()) throw new BrokenBarrierException();
    int mine = generation, index = parties - ++count;
    if (index == 0) {
      boolean done = false;
      try {
        if (action != null) action.run();
        done = true;
      } finally {
        if (!done) broken = mine;
      }
      next();
      return 0;
    }
    try {
      Turn.checkInterrupted(null);
      if (!Turn.waits(() -> generation != mine || broken == mine, until)) {
        broken = mine;
        throw new TimeoutException();
      }
    } catch (InterruptedException e) {
      broken = mine;
      throw e;
    }
    if (broken == mine) throw new BrokenBarrierException();
    return index;
  }

  private void next() {
    generation++;
    count = 0;
  }

  public int await() throws InterruptedException, BrokenBarrierException {
    try {
      return arrive(0, false);
    } catch (TimeoutException e) {
      throw new IllegalStateException(e);
    }
  }

  public int await(long time, TimeUnit unit) throws InterruptedException, BrokenBarrierException, TimeoutException {
    return arrive(unit.$end(time), true);
  }

  public boolean isBroken() {
    return broken == generation;
  }

  public void reset() {
    if (count > 0) broken = generation;
    next();
  }

  public int getParties() {
    return parties;
  }

  public int getNumberWaiting() {
    return count;
  }
}
