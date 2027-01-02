package java.util;

public interface Deque<E> extends Queue<E>, SequencedCollection<E> {
    void addFirst(E value);

    void addLast(E value);

    boolean offerFirst(E value);

    boolean offerLast(E value);

    E getFirst();

    E getLast();

    E peekFirst();

    E peekLast();

    E pollFirst();

    E pollLast();

    E removeFirst();

    E removeLast();

    boolean removeFirstOccurrence(Object value);

    boolean removeLastOccurrence(Object value);

    void push(E value);

    E pop();

    Iterator<E> descendingIterator();

    default Deque<E> reversed() {
        return new ReversedDeque<E>(this);
    }
}
