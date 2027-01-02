package java.util;

import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;

public final class Spliterators {
  private Spliterators() {}

  private static int sized(int flags) {
    return (flags & Spliterator.CONCURRENT) == 0 ? flags | Spliterator.SIZED | Spliterator.SUBSIZED : flags;
  }

  private static void check(int length, int from, int to) {
    if (from > to) {
      throw new ArrayIndexOutOfBoundsException("origin(" + from + ") > fence(" + to + ")");
    }
    if (from < 0) throw new ArrayIndexOutOfBoundsException(from);
    if (to > length) throw new ArrayIndexOutOfBoundsException(to);
  }

  /** What spliterator() of a collection gives, which the compiler calls here. */
  public static <T> Spliterator<T> $of(Iterable<T> all) {
    if (!(all instanceof Collection)) {
      return new Walk<T>(all.iterator(), Long.MAX_VALUE, 0, null);
    }
    Collection<T> held = (Collection<T>) all;
    int flags = 0;
    if (held instanceof SplitSource) {
      flags = ((SplitSource) held).$traits();
      if ((flags & Spliterator.CONCURRENT) == 0) return array(held, flags);
      return new Walk<T>(held.iterator(), held.size(), flags,
          held instanceof SortedSet ? ((SortedSet<T>) held).comparator() : null);
    }
    if (held instanceof ArrayDeque) {
      return array(held, Spliterator.ORDERED | Spliterator.NONNULL);
    }
    if (held instanceof PriorityQueue) return array(held, Spliterator.NONNULL);
    if (held instanceof List) {
      flags = Spliterator.ORDERED;
      if (held instanceof RandomAccess) return array(held, flags);
    } else if (held instanceof SortedSet) {
      flags = Spliterator.DISTINCT | Spliterator.SORTED | Spliterator.ORDERED | Spliterator.SIZED;
      return new Walk<T>(held.iterator(), held.size(), flags, ((SortedSet<T>) held).comparator());
    } else if (held instanceof HashSet && !(held instanceof LinkedHashSet)) {
      return new Walk<T>(held.iterator(), held.size(), Spliterator.DISTINCT | Spliterator.SIZED, null);
    } else if (held instanceof Set) {
      flags = held instanceof SequencedCollection
          ? Spliterator.DISTINCT | Spliterator.ORDERED
          : Spliterator.DISTINCT;
    }
    return new Walk<T>(held.iterator(), held.size(), sized(flags), null);
  }

  private static <T> Spliterator<T> array(Collection<T> held, int flags) {
    return new Part<T>(held.toArray(), 0, held.size(), sized(flags));
  }

  /* The two that a program calls in Arrays. */
  private static final int FIXED = Spliterator.ORDERED | Spliterator.IMMUTABLE;

  public static <T> Spliterator<T> spliterator(T[] array) {
    return new Part<T>(array, 0, array.length, sized(FIXED));
  }

  public static <T> Spliterator<T> spliterator(T[] array, int from, int to) {
    return spliterator(array, from, to, FIXED);
  }

  public static Spliterator.OfInt spliterator(int[] array) {
    return spliterator(array, 0, array.length, FIXED);
  }

  public static Spliterator.OfInt spliterator(int[] array, int from, int to) {
    return spliterator(array, from, to, FIXED);
  }

  public static Spliterator.OfLong spliterator(long[] array) {
    return spliterator(array, 0, array.length, FIXED);
  }

  public static Spliterator.OfLong spliterator(long[] array, int from, int to) {
    return spliterator(array, from, to, FIXED);
  }

  public static Spliterator.OfDouble spliterator(double[] array) {
    return spliterator(array, 0, array.length, FIXED);
  }

  public static Spliterator.OfDouble spliterator(double[] array, int from, int to) {
    return spliterator(array, from, to, FIXED);
  }

  public static <T> Spliterator<T> spliterator(Object[] array, int flags) {
    return new Part<T>(array, 0, array.length, sized(flags));
  }

  public static <T> Spliterator<T> spliterator(Object[] array, int from, int to, int flags) {
    check(array.length, from, to);
    return new Part<T>(array, from, to, sized(flags));
  }

  public static <T> Spliterator<T> spliterator(Collection<T> held, int flags) {
    return new Walk<T>(held.iterator(), held.size(), sized(flags), null);
  }

  public static <T> Spliterator<T> spliterator(Iterator<T> from, long size, int flags) {
    if (from == null) throw new NullPointerException();
    return new Walk<T>(from, size, sized(flags), null);
  }

  public static <T> Spliterator<T> spliteratorUnknownSize(Iterator<T> from, int flags) {
    if (from == null) throw new NullPointerException();
    return new Walk<T>(from, Long.MAX_VALUE, flags & ~(Spliterator.SIZED | Spliterator.SUBSIZED), null);
  }

  public static Spliterator.OfInt spliterator(int[] array, int flags) {
    return new Ints(array, 0, array.length, sized(flags));
  }

  public static Spliterator.OfInt spliterator(int[] array, int from, int to, int flags) {
    check(array.length, from, to);
    return new Ints(array, from, to, sized(flags));
  }

  public static Spliterator.OfLong spliterator(long[] array, int flags) {
    return new Longs(array, 0, array.length, sized(flags));
  }

  public static Spliterator.OfLong spliterator(long[] array, int from, int to, int flags) {
    check(array.length, from, to);
    return new Longs(array, from, to, sized(flags));
  }

  public static Spliterator.OfDouble spliterator(double[] array, int flags) {
    return new Doubles(array, 0, array.length, sized(flags));
  }

  public static Spliterator.OfDouble spliterator(double[] array, int from, int to, int flags) {
    check(array.length, from, to);
    return new Doubles(array, from, to, sized(flags));
  }

  public static <T> Spliterator<T> emptySpliterator() {
    return new Part<T>(new Object[0], 0, 0, sized(0));
  }

  public static Spliterator.OfInt emptyIntSpliterator() {
    return new Ints(new int[0], 0, 0, sized(0));
  }

  public static Spliterator.OfLong emptyLongSpliterator() {
    return new Longs(new long[0], 0, 0, sized(0));
  }

  public static Spliterator.OfDouble emptyDoubleSpliterator() {
    return new Doubles(new double[0], 0, 0, sized(0));
  }

  public static <T> Iterator<T> iterator(Spliterator<T> from) {
    return new Steps<T>(from);
  }

  public static PrimitiveIterator.OfInt iterator(Spliterator.OfInt from) {
    return new IntSteps(from);
  }

  public static PrimitiveIterator.OfLong iterator(Spliterator.OfLong from) {
    return new LongSteps(from);
  }

  public static PrimitiveIterator.OfDouble iterator(Spliterator.OfDouble from) {
    return new DoubleSteps(from);
  }

  /** Part of an array. */
  private static class Part<T> implements Spliterator<T> {
    private final Object[] array;
    private int at;
    private final int end, flags;
    /** A number that stands for an unknown size, or -1. */
    private long guess = -1;

    Part(Object[] array, int at, int end, int flags) {
      this.array = array;
      this.at = at;
      this.end = end;
      this.flags = flags;
    }

    public boolean tryAdvance(Consumer<T> action) {
      if (action == null) throw new NullPointerException();
      if (at >= end) return false;
      action.accept((T) array[at++]);
      return true;
    }

    public Spliterator<T> trySplit() {
      int from = at, middle = (from + end) >>> 1;
      if (from >= middle) return null;
      at = middle;
      Part<T> part = new Part<T>(array, from, middle, flags);
      if (guess >= 0) part.guess = guess = guess >>> 1;
      return part;
    }

    Part<T> unsized() {
      guess = Long.MAX_VALUE / 2;
      return this;
    }

    public long estimateSize() {
      return guess >= 0 ? guess : end - at;
    }

    public int characteristics() {
      return flags;
    }

    public Comparator<T> getComparator() {
      if (hasCharacteristics(Spliterator.SORTED)) return null;
      throw new IllegalStateException();
    }
  }

  /** What an iterator gives. A part is an array of the next elements, each larger. */
  private static class Walk<T> implements Spliterator<T> {
    private final Iterator<T> from;
    private final int flags;
    private final Comparator<T> order;
    private long size;
    private int batch;

    Walk(Iterator<T> from, long size, int flags, Comparator<T> order) {
      this.from = from;
      this.size = size;
      this.flags = flags;
      this.order = order;
    }

    public boolean tryAdvance(Consumer<T> action) {
      if (action == null) throw new NullPointerException();
      if (!from.hasNext()) return false;
      action.accept(from.next());
      return true;
    }

    public Spliterator<T> trySplit() {
      if (size <= 1 || !from.hasNext()) return null;
      int room = Math.min(batch + 1024, 1 << 25);
      if (room > size) room = (int) size;
      Object[] next = new Object[room];
      int count = 0;
      do {
        next[count++] = from.next();
      } while (count < room && from.hasNext());
      batch = count;
      Part<T> part = new Part<T>(next, 0, count, flags);
      if (size == Long.MAX_VALUE) return part.unsized();
      size -= count;
      return part;
    }

    public long estimateSize() {
      return size;
    }

    public int characteristics() {
      return flags;
    }

    public Comparator<T> getComparator() {
      if (hasCharacteristics(Spliterator.SORTED)) return order;
      throw new IllegalStateException();
    }
  }

  private static class Ints implements Spliterator.OfInt {
    private final int[] array;
    private int at;
    private final int end, flags;
    /** A number that stands for an unknown size, or -1. */
    private long guess = -1;

    Ints(int[] array, int at, int end, int flags) {
      this.array = array;
      this.at = at;
      this.end = end;
      this.flags = flags;
    }

    public boolean tryAdvance(IntConsumer action) {
      if (action == null) throw new NullPointerException();
      if (at >= end) return false;
      action.accept(array[at++]);
      return true;
    }

    public boolean tryAdvance(Consumer<Integer> action) {
      if (at >= end) return false;
      action.accept(array[at++]);
      return true;
    }

    public Spliterator.OfInt trySplit() {
      int from = at, middle = (from + end) >>> 1;
      if (from >= middle) return null;
      at = middle;
      Ints part = new Ints(array, from, middle, flags);
      if (guess >= 0) part.guess = guess = guess >>> 1;
      return part;
    }

    Ints unsized() {
      guess = Long.MAX_VALUE / 2;
      return this;
    }

    public long estimateSize() {
      return guess >= 0 ? guess : end - at;
    }

    public int characteristics() {
      return flags;
    }
  }

  private static class Longs implements Spliterator.OfLong {
    private final long[] array;
    private int at;
    private final int end, flags;
    /** A number that stands for an unknown size, or -1. */
    private long guess = -1;

    Longs(long[] array, int at, int end, int flags) {
      this.array = array;
      this.at = at;
      this.end = end;
      this.flags = flags;
    }

    public boolean tryAdvance(LongConsumer action) {
      if (action == null) throw new NullPointerException();
      if (at >= end) return false;
      action.accept(array[at++]);
      return true;
    }

    public boolean tryAdvance(Consumer<Long> action) {
      if (at >= end) return false;
      action.accept(array[at++]);
      return true;
    }

    public Spliterator.OfLong trySplit() {
      int from = at, middle = (from + end) >>> 1;
      if (from >= middle) return null;
      at = middle;
      Longs part = new Longs(array, from, middle, flags);
      if (guess >= 0) part.guess = guess = guess >>> 1;
      return part;
    }

    Longs unsized() {
      guess = Long.MAX_VALUE / 2;
      return this;
    }

    public long estimateSize() {
      return guess >= 0 ? guess : end - at;
    }

    public int characteristics() {
      return flags;
    }
  }

  private static class Doubles implements Spliterator.OfDouble {
    private final double[] array;
    private int at;
    private final int end, flags;
    /** A number that stands for an unknown size, or -1. */
    private long guess = -1;

    Doubles(double[] array, int at, int end, int flags) {
      this.array = array;
      this.at = at;
      this.end = end;
      this.flags = flags;
    }

    public boolean tryAdvance(DoubleConsumer action) {
      if (action == null) throw new NullPointerException();
      if (at >= end) return false;
      action.accept(array[at++]);
      return true;
    }

    public boolean tryAdvance(Consumer<Double> action) {
      if (at >= end) return false;
      action.accept(array[at++]);
      return true;
    }

    public Spliterator.OfDouble trySplit() {
      int from = at, middle = (from + end) >>> 1;
      if (from >= middle) return null;
      at = middle;
      Doubles part = new Doubles(array, from, middle, flags);
      if (guess >= 0) part.guess = guess = guess >>> 1;
      return part;
    }

    Doubles unsized() {
      guess = Long.MAX_VALUE / 2;
      return this;
    }

    public long estimateSize() {
      return guess >= 0 ? guess : end - at;
    }

    public int characteristics() {
      return flags;
    }
  }

  private static class Steps<T> implements Iterator<T>, Consumer<T> {
    private final Spliterator<T> from;
    private boolean ready;
    private T next;

    Steps(Spliterator<T> from) {
      this.from = from;
    }

    public void accept(T value) {
      ready = true;
      next = value;
    }

    public boolean hasNext() {
      if (!ready) from.tryAdvance(this);
      return ready;
    }

    public T next() {
      if (!hasNext()) throw new NoSuchElementException();
      ready = false;
      T value = next;
      next = null;
      return value;
    }
  }

  private static class IntSteps implements PrimitiveIterator.OfInt, IntConsumer {
    private final Spliterator.OfInt from;
    private boolean ready;
    private int next;

    IntSteps(Spliterator.OfInt from) {
      this.from = from;
    }

    public void accept(int value) {
      ready = true;
      next = value;
    }

    public boolean hasNext() {
      if (!ready) from.tryAdvance((IntConsumer) this);
      return ready;
    }

    public int nextInt() {
      if (!hasNext()) throw new NoSuchElementException();
      ready = false;
      return next;
    }
  }

  private static class LongSteps implements PrimitiveIterator.OfLong, LongConsumer {
    private final Spliterator.OfLong from;
    private boolean ready;
    private long next;

    LongSteps(Spliterator.OfLong from) {
      this.from = from;
    }

    public void accept(long value) {
      ready = true;
      next = value;
    }

    public boolean hasNext() {
      if (!ready) from.tryAdvance((LongConsumer) this);
      return ready;
    }

    public long nextLong() {
      if (!hasNext()) throw new NoSuchElementException();
      ready = false;
      return next;
    }
  }

  private static class DoubleSteps implements PrimitiveIterator.OfDouble, DoubleConsumer {
    private final Spliterator.OfDouble from;
    private boolean ready;
    private double next;

    DoubleSteps(Spliterator.OfDouble from) {
      this.from = from;
    }

    public void accept(double value) {
      ready = true;
      next = value;
    }

    public boolean hasNext() {
      if (!ready) from.tryAdvance((DoubleConsumer) this);
      return ready;
    }

    public double nextDouble() {
      if (!hasNext()) throw new NoSuchElementException();
      ready = false;
      return next;
    }
  }

  /** Splits into arrays of the next elements. Only tryAdvance is missing. */
  public abstract static class AbstractSpliterator<T> implements Spliterator<T> {
    private final int flags;
    private long size;
    private int batch;

    protected AbstractSpliterator(long size, int flags) {
      this.size = size;
      this.flags = (flags & Spliterator.SIZED) != 0 ? flags | Spliterator.SUBSIZED : flags;
    }

    public Spliterator<T> trySplit() {
      if (size <= 1) return null;
      ArrayList<T> next = new ArrayList<T>();
      int room = Math.min(batch + 1024, 1 << 25);
      if (room > size) room = (int) size;
      while (next.size() < room && tryAdvance(value -> next.add(value))) {
      }
      if (next.isEmpty()) return null;
      batch = next.size();
      Part<T> part = new Part<T>(next.toArray(), 0, batch, flags);
      if (size == Long.MAX_VALUE) return part.unsized();
      size -= batch;
      return part;
    }

    public long estimateSize() {
      return size;
    }

    public int characteristics() {
      return flags;
    }
  }

  public abstract static class AbstractIntSpliterator implements Spliterator.OfInt {
    private final int flags;
    private long size;
    private int batch;

    protected AbstractIntSpliterator(long size, int flags) {
      this.size = size;
      this.flags = (flags & Spliterator.SIZED) != 0 ? flags | Spliterator.SUBSIZED : flags;
    }

    public boolean tryAdvance(Consumer<Integer> action) {
      return tryAdvance((IntConsumer) value -> action.accept(value));
    }

    public Spliterator.OfInt trySplit() {
      if (size <= 1) return null;
      int room = Math.min(batch + 1024, 1 << 25);
      if (room > size) room = (int) size;
      int[] next = new int[room];
      int[] count = new int[1];
      while (count[0] < room && tryAdvance((IntConsumer) value -> next[count[0]++] = value)) {
      }
      if (count[0] == 0) return null;
      batch = count[0];
      Ints part = new Ints(next, 0, batch, flags);
      if (size == Long.MAX_VALUE) return part.unsized();
      size -= batch;
      return part;
    }

    public long estimateSize() {
      return size;
    }

    public int characteristics() {
      return flags;
    }
  }

  public abstract static class AbstractLongSpliterator implements Spliterator.OfLong {
    private final int flags;
    private long size;
    private int batch;

    protected AbstractLongSpliterator(long size, int flags) {
      this.size = size;
      this.flags = (flags & Spliterator.SIZED) != 0 ? flags | Spliterator.SUBSIZED : flags;
    }

    public boolean tryAdvance(Consumer<Long> action) {
      return tryAdvance((LongConsumer) value -> action.accept(value));
    }

    public Spliterator.OfLong trySplit() {
      if (size <= 1) return null;
      int room = Math.min(batch + 1024, 1 << 25);
      if (room > size) room = (int) size;
      long[] next = new long[room];
      int[] count = new int[1];
      while (count[0] < room && tryAdvance((LongConsumer) value -> next[count[0]++] = value)) {
      }
      if (count[0] == 0) return null;
      batch = count[0];
      Longs part = new Longs(next, 0, batch, flags);
      if (size == Long.MAX_VALUE) return part.unsized();
      size -= batch;
      return part;
    }

    public long estimateSize() {
      return size;
    }

    public int characteristics() {
      return flags;
    }
  }

  public abstract static class AbstractDoubleSpliterator implements Spliterator.OfDouble {
    private final int flags;
    private long size;
    private int batch;

    protected AbstractDoubleSpliterator(long size, int flags) {
      this.size = size;
      this.flags = (flags & Spliterator.SIZED) != 0 ? flags | Spliterator.SUBSIZED : flags;
    }

    public boolean tryAdvance(Consumer<Double> action) {
      return tryAdvance((DoubleConsumer) value -> action.accept(value));
    }

    public Spliterator.OfDouble trySplit() {
      if (size <= 1) return null;
      int room = Math.min(batch + 1024, 1 << 25);
      if (room > size) room = (int) size;
      double[] next = new double[room];
      int[] count = new int[1];
      while (count[0] < room && tryAdvance((DoubleConsumer) value -> next[count[0]++] = value)) {
      }
      if (count[0] == 0) return null;
      batch = count[0];
      Doubles part = new Doubles(next, 0, batch, flags);
      if (size == Long.MAX_VALUE) return part.unsized();
      size -= batch;
      return part;
    }

    public long estimateSize() {
      return size;
    }

    public int characteristics() {
      return flags;
    }
  }
}
