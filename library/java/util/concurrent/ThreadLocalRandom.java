package java.util.concurrent;

import java.util.Random;

/** The random numbers of a thread. All threads share them here, because they take turns. */
public final class ThreadLocalRandom extends Random {
  private static ThreadLocalRandom own;
  private boolean ready;

  private ThreadLocalRandom() {
    super();
    ready = true;
  }

  public static ThreadLocalRandom current() {
    if (own == null) own = new ThreadLocalRandom();
    return own;
  }

  public void setSeed(long seed) {
    if (ready) throw new UnsupportedOperationException();
    super.setSeed(seed);
  }
}
