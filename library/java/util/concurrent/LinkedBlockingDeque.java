package java.util.concurrent;

import java.lang.Turn;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.SplitSource;
import java.util.Spliterator;

/** A deque with room for a number of values. */
public class LinkedBlockingDeque<E> extends ArrayDeque<E> implements BlockingDeque<E>, SplitSource {
  private final int capacity;

  public LinkedBlockingDeque() {
    this(Integer.MAX_VALUE);
  }

  public LinkedBlockingDeque(int capacity) {
    super(Math.min(capacity, 16));
    if (capacity <= 0) throw new IllegalArgumentException();
    this.capacity = capacity;
  }

  public LinkedBlockingDeque(Collection<E> other) {
    this(Integer.MAX_VALUE);
    addAll(other);
  }

  /** What an error calls this. */
  String $kind() {
    return "Deque";
  }

  private boolean room(E value) {
    if (value == null) throw new NullPointerException();
    return size() < capacity;
  }

  private void waitForRoom(E value) throws InterruptedException {
    if (value == null) throw new NullPointerException();
    Turn.checkInterrupted(null);
    Turn.waits(() -> size() < capacity, 0);
  }

  private boolean waitForRoom(E value, long time, TimeUnit unit) throws InterruptedException {
    if (value == null) throw new NullPointerException();
    Turn.checkInterrupted(null);
    return Turn.waits(() -> size() < capacity, unit.$end(time));
  }

  @Override
  public void addFirst(E value) {
    if (!room(value)) throw new IllegalStateException($kind() + " full");
    super.addFirst(value);
  }

  @Override
  public void addLast(E value) {
    if (!room(value)) throw new IllegalStateException($kind() + " full");
    super.addLast(value);
  }

  @Override
  public boolean offer(E value) {
    return offerLast(value);
  }

  @Override
  public boolean offerFirst(E value) {
    if (!room(value)) return false;
    super.addFirst(value);
    return true;
  }

  @Override
  public boolean offerLast(E value) {
    if (!room(value)) return false;
    super.addLast(value);
    return true;
  }

  @Override
  public void put(E value) throws InterruptedException {
    putLast(value);
  }

  @Override
  public void putFirst(E value) throws InterruptedException {
    waitForRoom(value);
    super.addFirst(value);
  }

  @Override
  public void putLast(E value) throws InterruptedException {
    waitForRoom(value);
    super.addLast(value);
  }

  @Override
  public boolean offer(E value, long time, TimeUnit unit) throws InterruptedException {
    return offerLast(value, time, unit);
  }

  @Override
  public boolean offerFirst(E value, long time, TimeUnit unit) throws InterruptedException {
    return waitForRoom(value, time, unit) && offerFirst(value);
  }

  @Override
  public boolean offerLast(E value, long time, TimeUnit unit) throws InterruptedException {
    return waitForRoom(value, time, unit) && offerLast(value);
  }

  @Override
  public E take() throws InterruptedException {
    return takeFirst();
  }

  @Override
  public E takeFirst() throws InterruptedException {
    Turn.checkInterrupted(null);
    Turn.waits(() -> !isEmpty(), 0);
    return pollFirst();
  }

  @Override
  public E takeLast() throws InterruptedException {
    Turn.checkInterrupted(null);
    Turn.waits(() -> !isEmpty(), 0);
    return pollLast();
  }

  @Override
  public E poll(long time, TimeUnit unit) throws InterruptedException {
    return pollFirst(time, unit);
  }

  @Override
  public E pollFirst(long time, TimeUnit unit) throws InterruptedException {
    Turn.checkInterrupted(null);
    Turn.waits(() -> !isEmpty(), unit.$end(time));
    return pollFirst();
  }

  @Override
  public E pollLast(long time, TimeUnit unit) throws InterruptedException {
    Turn.checkInterrupted(null);
    Turn.waits(() -> !isEmpty(), unit.$end(time));
    return pollLast();
  }

  @Override
  public int remainingCapacity() {
    return capacity - size();
  }

  public int $traits() {
    return Spliterator.ORDERED | Spliterator.NONNULL | Spliterator.CONCURRENT;
  }
}
