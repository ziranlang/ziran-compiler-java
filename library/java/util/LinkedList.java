package java.util;

import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.function.UnaryOperator;

public class LinkedList<E> extends AbstractSequentialList<E> implements Deque<E> {
    /** The ends of the chain: HEAD.after is the first link, HEAD.before the last. */
    final Link<E> head;
    int count;
    int changes;

    public LinkedList() {
        head = new Link<E>(null);
    }

    public LinkedList(Collection<E> other) {
        head = new Link<E>(null);
        addAll(other);
    }

    void insert(Link<E> before, E value) {
        Link<E> link = new Link<E>(value);
        link.after = before;
        link.before = before.before;
        before.before.after = link;
        before.before = link;
        count++;
        changes++;
    }

    E unlink(Link<E> link) {
        link.before.after = link.after;
        link.after.before = link.before;
        count--;
        changes++;
        return link.value;
    }

    Link<E> link(int index) {
        if (index < 0 || index >= count) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + count);
        }
        Link<E> link = head;
        if (index < count >> 1) {
            for (int i = 0; i <= index; i++)
                link = link.after;
        } else {
            for (int i = count; i > index; i--)
                link = link.before;
        }
        return link;
    }

    Link<E> place(int index) {
        return index == count ? head : link(index);
    }

    public int size() {
        return count;
    }

    public boolean add(E value) {
        addLast(value);
        return true;
    }

    public boolean offer(E value) {
        addLast(value);
        return true;
    }

    public boolean offerFirst(E value) {
        addFirst(value);
        return true;
    }

    public boolean offerLast(E value) {
        addLast(value);
        return true;
    }

    public void push(E value) {
        addFirst(value);
    }

    public E pop() {
        return removeFirst();
    }

    public E peek() {
        return peekFirst();
    }

    public E poll() {
        return pollFirst();
    }

    public E element() {
        return getFirst();
    }

    public E remove() {
        return removeFirst();
    }

    private void filled() {
        if (size() == 0)
            throw new NoSuchElementException();
    }

    public E getFirst() {
        filled();
        return peekFirst();
    }

    public E getLast() {
        filled();
        return peekLast();
    }

    public E removeFirst() {
        filled();
        return pollFirst();
    }

    public E removeLast() {
        filled();
        return pollLast();
    }

    private boolean removeNext(Iterator<E> each, Object value) {
        while (each.hasNext()) {
            E next = each.next();
            if (value == null ? next == null : value.equals(next)) {
                each.remove();
                return true;
            }
        }
        return false;
    }

    public boolean removeFirstOccurrence(Object value) {
        return removeNext(iterator(), value);
    }

    public boolean removeLastOccurrence(Object value) {
        return removeNext(descendingIterator(), value);
    }

    public void addFirst(E value) {
        insert(head.after, value);
    }

    public void addLast(E value) {
        insert(head, value);
    }

    public E peekFirst() {
        return count == 0 ? null : head.after.value;
    }

    public E peekLast() {
        return count == 0 ? null : head.before.value;
    }

    public E pollFirst() {
        return count == 0 ? null : unlink(head.after);
    }

    public E pollLast() {
        return count == 0 ? null : unlink(head.before);
    }

    public void clear() {
        head.after = head;
        head.before = head;
        count = 0;
        changes++;
    }

    public E get(int index) {
        return link(index).value;
    }

    public E set(int index, E value) {
        Link<E> link = link(index);
        E old = link.value;
        link.value = value;
        return old;
    }

    public void add(int index, E value) {
        insert(place(index), value);
    }

    public E remove(int index) {
        return unlink(link(index));
    }

    public boolean addAll(int index, Collection<E> other) {
        Link<E> before = place(index);
        Object[] values = other.toArray();
        for (int i = 0; i < values.length; i++) {
            insert(before, (E) values[i]);
        }
        return values.length != 0;
    }

    public int indexOf(Object value) {
        int index = 0;
        for (Link<E> link = head.after; link != head; link = link.after) {
            if (value == null ? link.value == null : value.equals(link.value))
                return index;
            index++;
        }
        return -1;
    }

    public int lastIndexOf(Object value) {
        int index = count - 1;
        for (Link<E> link = head.before; link != head; link = link.before) {
            if (value == null ? link.value == null : value.equals(link.value))
                return index;
            index--;
        }
        return -1;
    }

    public void sort(Comparator<E> order) {
        Object[] values = toArray();
        Sorting.sort(values, 0, values.length, (Comparator<Object>) order);
        int i = 0;
        for (Link<E> link = head.after; link != head; link = link.after) {
            link.value = (E) values[i++];
        }
    }

    public void replaceAll(UnaryOperator<E> change) {
        for (Link<E> link = head.after; link != head; link = link.after) {
            link.value = change.apply(link.value);
        }
    }

    public Iterator<E> iterator() {
        return new LinkCursor<E>(this, 0);
    }

    public ListIterator<E> listIterator() {
        return new LinkCursor<E>(this, 0);
    }

    public ListIterator<E> listIterator(int index) {
        return new LinkCursor<E>(this, index);
    }

    public Iterator<E> descendingIterator() {
        return new BackCursor<E>(new LinkCursor<E>(this, count));
    }

    public LinkedList<E> reversed() {
        return new ReversedLinks<E>(this);
    }

    public Object clone() {
        return new LinkedList<E>((Collection<E>) this);
    }
}
