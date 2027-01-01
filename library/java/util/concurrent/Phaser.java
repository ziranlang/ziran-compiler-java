package java.util.concurrent;

import java.lang.Turn;
import java.util.concurrent.TimeoutException;

/** Threads that go through phases together. Their number can change. */
public class Phaser {
  private static final int MOST = 65535;

  private final Phaser parent, root;
  private int parties, left, phase;

  public Phaser() {
    this(null, 0);
  }

  public Phaser(int parties) {
    this(null, parties);
  }

  public Phaser(Phaser parent) {
    this(parent, 0);
  }

  public Phaser(Phaser parent, int parties) {
    if (parties < 0 || parties > MOST) throw new IllegalArgumentException("Illegal number of parties");
    this.parent = parent;
    root = parent == null ? this : parent.root;
    phase = root.phase;
    bulkRegister(parties);
  }

  /** Brings this phaser to the phase of its root. */
  private void refresh() {
    if (phase != root.phase) {
      phase = root.phase;
      if (phase >= 0) left = parties;
    }
  }

  public int register() {
    return bulkRegister(1);
  }

  public int bulkRegister(int count) {
    if (count < 0) throw new IllegalArgumentException();
    refresh();
    if (phase < 0 || count == 0) return phase;
    if (parties + count > MOST) {
      throw new IllegalStateException("Attempt to register more than " + MOST + " parties for " + this);
    }
    if (parent != null && parties == 0) parent.register();
    left += count;
    parties += count;
    return phase;
  }

  private int arrive(boolean leaves) {
    refresh();
    int now = phase;
    if (now < 0) return now;
    if (left == 0) throw new IllegalStateException("Attempted arrival of unregistered party for " + this);
    left--;
    if (leaves) parties--;
    if (left == 0) {
      if (parent != null) {
        parent.arrive(parties == 0);
      } else {
        boolean ends = onAdvance(now, parties);
        left = parties;
        phase = ends ? (now + 1) | Integer.MIN_VALUE : (now + 1) & Integer.MAX_VALUE;
      }
    }
    return now;
  }

  public int arrive() {
    return arrive(false);
  }

  public int arriveAndDeregister() {
    return arrive(true);
  }

  public int arriveAndAwaitAdvance() {
    return awaitAdvance(arrive(false));
  }

  public int awaitAdvance(int phase) {
    if (phase < 0) return phase;
    if (root.phase == phase) Turn.await(() -> root.phase != phase, 0);
    return root.phase;
  }

  public int awaitAdvanceInterruptibly(int phase) throws InterruptedException {
    if (phase < 0) return phase;
    Turn.waits(() -> root.phase != phase, 0);
    return root.phase;
  }

  public int awaitAdvanceInterruptibly(int phase, long time, TimeUnit unit)
      throws InterruptedException, TimeoutException {
    if (phase < 0) return phase;
    if (!Turn.waits(() -> root.phase != phase, unit.$end(time))) throw new TimeoutException();
    return root.phase;
  }

  /** Runs at the end of a phase. Answers whether the phaser ends with it. */
  protected boolean onAdvance(int phase, int parties) {
    return parties == 0;
  }

  public void forceTermination() {
    root.phase |= Integer.MIN_VALUE;
  }

  public boolean isTerminated() {
    return root.phase < 0;
  }

  public final int getPhase() {
    return root.phase;
  }

  public int getRegisteredParties() {
    return parties;
  }

  public int getUnarrivedParties() {
    refresh();
    return left;
  }

  public int getArrivedParties() {
    return parties - getUnarrivedParties();
  }

  public Phaser getParent() {
    return parent;
  }

  public Phaser getRoot() {
    return root;
  }

  @Override
  public String toString() {
    return "java.util.concurrent.Phaser@" + Integer.toHexString(hashCode()) + "[phase = " + getPhase()
        + " parties = " + getRegisteredParties() + " arrived = " + getArrivedParties() + "]";
  }
}
