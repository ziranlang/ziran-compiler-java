package java.util;

import java.util.EmptyStackException;

public class Stack<E> extends Vector<E> {
  public Stack() {
    super();
  }

  public E push(E value) {
    add(value);
    return value;
  }

  public E peek() {
    if (count == 0) throw new EmptyStackException();
    return get(count - 1);
  }

  public E pop() {
    if (count == 0) throw new EmptyStackException();
    return remove(count - 1);
  }

  public boolean empty() {
    return count == 0;
  }

  public int search(Object value) {
    int index = lastIndexOf(value);
    return index < 0 ? -1 : count - index;
  }

  public Object clone() {
    Stack<E> copy = new Stack<E>();
    copy.addAll(this);
    return copy;
  }
}
