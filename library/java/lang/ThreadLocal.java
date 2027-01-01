package java.lang;

import java.util.function.Supplier;

/** A value for each thread. */
public class ThreadLocal<T> {
  private static final class Entry {
    final Turn turn;
    Object value;
    Entry next;

    Entry(Turn turn, Object value, Entry next) {
      this.turn = turn;
      this.value = value;
      this.next = next;
    }
  }

  private Entry entries;

  public ThreadLocal() {}

  protected T initialValue() {
    return null;
  }

  public static <S> ThreadLocal<S> withInitial(Supplier<? extends S> first) {
    if (first == null) throw new NullPointerException();
    return new ThreadLocal<S>() {
      @Override
      protected S initialValue() {
        return first.get();
      }
    };
  }

  /** The entry of this thread. Those of ended threads go. */
  private Entry own() {
    Turn self = Turn.now();
    Entry before = null, own = null;
    for (Entry entry = entries; entry != null; entry = entry.next) {
      if (entry.turn == self) own = entry;
      if (!entry.turn.ended) {
        before = entry;
      } else if (before == null) {
        entries = entry.next;
      } else {
        before.next = entry.next;
      }
    }
    return own;
  }

  @SuppressWarnings("unchecked")
  public T get() {
    Entry own = own();
    if (own == null) {
      T value = initialValue();
      set(value);
      return value;
    }
    return (T) own.value;
  }

  public void set(T value) {
    Entry own = own();
    if (own == null) {
      entries = new Entry(Turn.now(), value, entries);
    } else {
      own.value = value;
    }
  }

  public void remove() {
    Entry own = own(), before = null;
    for (Entry entry = entries; entry != null; entry = entry.next) {
      if (entry != own) {
        before = entry;
      } else if (before == null) {
        entries = entry.next;
      } else {
        before.next = entry.next;
      }
    }
  }
}
