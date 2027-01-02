package java.util.concurrent;

import java.lang.Turn;
import java.util.Collection;

public class LinkedTransferQueue<E> extends LinkedBlockingQueue<E> implements TransferQueue<E> {
  private int readers;

  public LinkedTransferQueue() {
    super();
  }

  public LinkedTransferQueue(Collection<E> other) {
    super(other);
  }

  @Override
  public E take() throws InterruptedException {
    readers++;
    try {
      return super.take();
    } finally {
      readers--;
    }
  }

  @Override
  public E poll(long time, TimeUnit unit) throws InterruptedException {
    readers++;
    try {
      return super.poll(time, unit);
    } finally {
      readers--;
    }
  }

  @Override
  public int remainingCapacity() {
    return Integer.MAX_VALUE;
  }

  @Override
  public boolean hasWaitingConsumer() {
    return readers > 0;
  }

  @Override
  public int getWaitingConsumerCount() {
    return readers;
  }

  @Override
  public boolean tryTransfer(E value) {
    if (value == null) throw new NullPointerException();
    return readers > size() && offer(value);
  }

  private boolean holds(E value) {
    for (E each : this) {
      if (each == value) return true;
    }
    return false;
  }

  private boolean give(E value, double until) throws InterruptedException {
    if (value == null) throw new NullPointerException();
    Turn.checkInterrupted(null);
    add(value);
    boolean taken = false;
    try {
      taken = Turn.waits(() -> !holds(value), until);
      return taken;
    } finally {
      if (!taken) removeLastOccurrence(value);
    }
  }

  @Override
  public void transfer(E value) throws InterruptedException {
    give(value, 0);
  }

  @Override
  public boolean tryTransfer(E value, long time, TimeUnit unit) throws InterruptedException {
    return give(value, unit.$end(time));
  }
}
