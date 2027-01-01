package java.util;

import java.util.Comparator;

/** A stable merge sort, as the order of equal elements must stay. */
class Sorting {
  static int compare(Object a, Object b, Comparator<Object> order) {
    return order != null ? order.compare(a, b) : ((Comparable<Object>) a).compareTo(b);
  }

  static <T> Comparator<T> reverse(Comparator<Object> order) {
    return (a, b) -> compare(b, a, order);
  }

  static void sort(Object[] items, int from, int to, Comparator<Object> order) {
    for (int i = from; i < to && order == null; i++) {
      if (items[i] == null) throw new NullPointerException();
    }
    if (to - from > 1) {
      Object[] buffer = new Object[to];
      System.arraycopy(items, from, buffer, from, to - from);
      split(buffer, items, from, to, order);
    }
  }

  /** Sort the same elements of both arrays into ITEMS. */
  private static void split(
      Object[] buffer, Object[] items, int from, int to, Comparator<Object> order) {
    if (to - from < 7) {
      for (int i = from + 1; i < to; i++) {
        Object value = items[i];
        int at = i;
        while (at > from && compare(items[at - 1], value, order) > 0) {
          items[at] = items[at - 1];
          at--;
        }
        items[at] = value;
      }
      return;
    }
    int middle = (from + to) >>> 1;
    split(items, buffer, from, middle, order);
    split(items, buffer, middle, to, order);
    int left = from;
    int right = middle;
    for (int i = from; i < to; i++) {
      if (right >= to || (left < middle && compare(buffer[left], buffer[right], order) <= 0)) {
        items[i] = buffer[left++];
      } else {
        items[i] = buffer[right++];
      }
    }
  }

  /** Whether two lists hold equal elements in the same order. */
  static <T> boolean same(List<T> a, List<T> b) {
    Iterator<T> left = a.iterator();
    Iterator<T> right = b.iterator();
    while (left.hasNext() && right.hasNext()) {
      T value = left.next();
      T other = right.next();
      if (value == null ? other != null : !value.equals(other)) return false;
    }
    return !left.hasNext() && !right.hasNext();
  }

  static <T> int hash(List<T> list) {
    int hash = 1;
    Iterator<T> each = list.iterator();
    while (each.hasNext()) {
      T value = each.next();
      hash = 31 * hash + (value == null ? 0 : value.hashCode());
    }
    return hash;
  }
}
