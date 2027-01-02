package java.util.concurrent.locks;

/** Remembers the thread that owns something alone. */
public abstract class AbstractOwnableSynchronizer {
  private Thread $owner;

  protected AbstractOwnableSynchronizer() {}

  protected final void setExclusiveOwnerThread(Thread thread) {
    $owner = thread;
  }

  protected final Thread getExclusiveOwnerThread() {
    return $owner;
  }
}
