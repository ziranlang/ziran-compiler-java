package java.util;

import java.util.Comparator;
import java.util.function.UnaryOperator;

/** A linked list from its last element to its first. */
class ReversedLinks<E> extends LinkedList<E> {
    final LinkedList<E> links;
    final ReversedList<E> list;

    ReversedLinks(LinkedList<E> links) {
        this.links = links;
        list = new ReversedList<E>(links);
    }

    public int size() {
        return links.size();
    }

    public boolean add(E value) {
        links.addFirst(value);
        return true;
    }

    public boolean offer(E value) {
        return add(value);
    }

    public boolean offerFirst(E value) {
        return links.offerLast(value);
    }

    public boolean offerLast(E value) {
        return links.offerFirst(value);
    }

    public void push(E value) {
        links.addLast(value);
    }

    public E pop() {
        return links.removeLast();
    }

    public E peek() {
        return links.peekLast();
    }

    public E poll() {
        return links.pollLast();
    }

    public E element() {
        return links.getLast();
    }

    public E remove() {
        return links.removeLast();
    }

    public E getFirst() {
        return links.getLast();
    }

    public E getLast() {
        return links.getFirst();
    }

    public E removeFirst() {
        return links.removeLast();
    }

    public E removeLast() {
        return links.removeFirst();
    }

    public boolean removeFirstOccurrence(Object value) {
        return links.removeLastOccurrence(value);
    }

    public boolean removeLastOccurrence(Object value) {
        return links.removeFirstOccurrence(value);
    }

    public boolean remove(Object value) {
        return links.removeLastOccurrence(value);
    }

    public void addFirst(E value) {
        links.addLast(value);
    }

    public void addLast(E value) {
        links.addFirst(value);
    }

    public E peekFirst() {
        return links.peekLast();
    }

    public E peekLast() {
        return links.peekFirst();
    }

    public E pollFirst() {
        return links.pollLast();
    }

    public E pollLast() {
        return links.pollFirst();
    }

    public void clear() {
        links.clear();
    }

    public E get(int index) {
        return list.get(index);
    }

    public E set(int index, E value) {
        return list.set(index, value);
    }

    public void add(int index, E value) {
        list.add(index, value);
    }

    public E remove(int index) {
        return list.remove(index);
    }

    public boolean addAll(int index, Collection<E> other) {
        return list.addAll(index, other);
    }

    public int indexOf(Object value) {
        int index = links.lastIndexOf(value);
        return index < 0 ? index : links.size() - 1 - index;
    }

    public int lastIndexOf(Object value) {
        int index = links.indexOf(value);
        return index < 0 ? index : links.size() - 1 - index;
    }

    public void sort(Comparator<E> order) {
        links.sort(Collections.reverseOrder(order));
    }

    public void replaceAll(UnaryOperator<E> change) {
        list.replaceAll(change);
    }

    public Iterator<E> iterator() {
        return links.descendingIterator();
    }

    public ListIterator<E> listIterator() {
        return list.listIterator();
    }

    public ListIterator<E> listIterator(int index) {
        return list.listIterator(index);
    }

    public Iterator<E> descendingIterator() {
        return links.iterator();
    }

    public LinkedList<E> reversed() {
        return links;
    }
}
