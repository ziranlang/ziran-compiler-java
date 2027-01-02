package java.util;

/** A deque from its last element to its first. */
class ReversedDeque<E> extends AbstractDeque<E> {
    final Deque<E> deque;

    ReversedDeque(Deque<E> deque) {
        this.deque = deque;
    }

    public int size() {
        return deque.size();
    }

    public void clear() {
        deque.clear();
    }

    public boolean contains(Object value) {
        return deque.contains(value);
    }

    public boolean remove(Object value) {
        return deque.removeLastOccurrence(value);
    }

    public void addFirst(E value) {
        deque.addLast(value);
    }

    public void addLast(E value) {
        deque.addFirst(value);
    }

    public E peekFirst() {
        return deque.peekLast();
    }

    public E peekLast() {
        return deque.peekFirst();
    }

    public E pollFirst() {
        return deque.pollLast();
    }

    public E pollLast() {
        return deque.pollFirst();
    }

    public Iterator<E> iterator() {
        return deque.descendingIterator();
    }

    public Iterator<E> descendingIterator() {
        return deque.iterator();
    }

    public Deque<E> reversed() {
        return deque;
    }
}
