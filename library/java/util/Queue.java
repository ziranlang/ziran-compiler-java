package java.util;

public interface Queue<E> extends Collection<E> {
  boolean offer(E value);

  E peek();

  E element();

  E poll();

  E remove();
}
