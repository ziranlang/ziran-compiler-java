package java.util;

import java.util.Comparator;

/** What java.util.Arrays does with arrays of objects, and the texts of fractions. */
public class ObjectArrays {
  private static void check(int length, int from, int to) {
    if (from > to) {
      throw new IllegalArgumentException("fromIndex(" + from + ") > toIndex(" + to + ")");
    }
    if (from < 0 || to > length) {
      throw new ArrayIndexOutOfBoundsException("Array index out of range: " + (from < 0 ? from : to));
    }
  }

  public static String toString(float[] values) {
    if (values == null) return "null";
    String text = "[";
    for (int i = 0; i < values.length; i++) text += (i > 0 ? ", " : "") + values[i];
    return text + "]";
  }

  public static String toString(double[] values) {
    if (values == null) return "null";
    String text = "[";
    for (int i = 0; i < values.length; i++) text += (i > 0 ? ", " : "") + values[i];
    return text + "]";
  }

  public static String toString(Object[] values) {
    if (values == null) return "null";
    String text = "[";
    for (int i = 0; i < values.length; i++) text += (i > 0 ? ", " : "") + values[i];
    return text + "]";
  }

  public static void sort(Object[] values) {
    Sorting.sort(values, 0, values.length, null);
  }

  public static void sort(Object[] values, int from, int to) {
    check(values.length, from, to);
    Sorting.sort(values, from, to, null);
  }

  public static <T> void sort(T[] values, Comparator<T> order) {
    Sorting.sort(values, 0, values.length, (Comparator<Object>)order);
  }

  public static <T> void sort(T[] values, int from, int to, Comparator<T> order) {
    check(values.length, from, to);
    Sorting.sort(values, from, to, (Comparator<Object>)order);
  }

  public static void parallelSort(Object[] values) {
    sort(values);
  }

  public static <T> void parallelSort(T[] values, Comparator<T> order) {
    sort(values, order);
  }

  public static void fill(Object[] values, Object value) {
    for (int i = 0; i < values.length; i++) values[i] = value;
  }

  public static void fill(Object[] values, int from, int to, Object value) {
    check(values.length, from, to);
    for (int i = from; i < to; i++) values[i] = value;
  }

  public static <T> T[] copyOf(T[] values, int length) {
    return copyOfRange(values, 0, length);
  }

  public static <T> T[] copyOfRange(T[] values, int from, int to) {
    if (from > to) {
      if (from == 0) throw new NegativeArraySizeException("" + to);
      throw new IllegalArgumentException(from + " > " + to);
    }
    if (from < 0 || from > values.length) {
      throw new ArrayIndexOutOfBoundsException("" + from);
    }
    T[] copy = (T[])new Object[to - from];
    for (int i = from; i < to && i < values.length; i++) copy[i - from] = values[i];
    return copy;
  }

  public static boolean equals(Object[] a, Object[] b) {
    if (a == b) return true;
    if (a == null || b == null || a.length != b.length) return false;
    for (int i = 0; i < a.length; i++) {
      if (a[i] == null ? b[i] != null : !a[i].equals(b[i])) return false;
    }
    return true;
  }

  public static int hashCode(Object[] values) {
    if (values == null) return 0;
    int hash = 1;
    for (int i = 0; i < values.length; i++) {
      hash = 31 * hash + (values[i] == null ? 0 : values[i].hashCode());
    }
    return hash;
  }

  public static int binarySearch(Object[] values, Object key) {
    return search(values, key, null);
  }

  public static <T> int binarySearch(T[] values, T key, Comparator<T> order) {
    return search(values, key, (Comparator<Object>)order);
  }

  private static int search(Object[] values, Object key, Comparator<Object> order) {
    int low = 0;
    int high = values.length - 1;
    while (low <= high) {
      int middle = (low + high) >>> 1;
      int way = Sorting.compare(values[middle], key, order);
      if (way == 0) return middle;
      if (way < 0) low = middle + 1;
      else high = middle - 1;
    }
    return -(low + 1);
  }
}
