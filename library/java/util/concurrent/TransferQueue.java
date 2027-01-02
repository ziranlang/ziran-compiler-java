package java.util.concurrent;

/** A queue whose writers can wait until a reader has their value. */
public interface TransferQueue<E> extends BlockingQueue<E> {
  boolean tryTransfer(E value);

  void transfer(E value) throws InterruptedException;

  boolean tryTransfer(E value, long time, TimeUnit unit) throws InterruptedException;

  boolean hasWaitingConsumer();

  int getWaitingConsumerCount();
}
