package java.util;

class CheckedQueue<E> extends CheckedCollection<E> implements Queue<E> {
  final Queue<E> queue;

  CheckedQueue(Queue<E> queue, Class<E> type) {
    super(queue, type);
    this.queue = queue;
  }

  public boolean offer(E value) {
    return queue.offer(checked(value));
  }

  public E remove() {
    return queue.remove();
  }

  public E poll() {
    return queue.poll();
  }

  public E element() {
    return queue.element();
  }

  public E peek() {
    return queue.peek();
  }

  public boolean equals(Object other) {
    return other == this || queue.equals(other);
  }

  public int hashCode() {
    return queue.hashCode();
  }
}
