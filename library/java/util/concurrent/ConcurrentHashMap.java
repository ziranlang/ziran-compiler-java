package java.util.concurrent;

import java.util.Collection;
import java.util.ConcurrentTable;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.DoubleBinaryOperator;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;
import java.util.function.LongBinaryOperator;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntBiFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongBiFunction;
import java.util.function.ToLongFunction;

/** Java threads take turns here, so no step of this map is ever split. Its bulk methods go
 * through the entries in their order, whatever the threshold is. */
public class ConcurrentHashMap<K, V> extends ConcurrentTable<K, V> implements ConcurrentMap<K, V> {
  public ConcurrentHashMap() {
    super();
  }

  public ConcurrentHashMap(int capacity) {
    super(capacity + (capacity >>> 1) + 1);
  }

  public ConcurrentHashMap(int capacity, float load) {
    this(capacity, load, 1);
  }

  public ConcurrentHashMap(int capacity, float load, int writers) {
    super($table(capacity, load, writers));
  }

  public ConcurrentHashMap(Map<K, V> other) {
    super();
    putAll(other);
  }

  private static int $table(int capacity, float load, int writers) {
    if (!(load > 0.0f) || capacity < 0 || writers <= 0) throw new IllegalArgumentException();
    return (int) (1.0 + Math.max(capacity, writers) / load);
  }

  public long mappingCount() {
    return size();
  }

  public static <T> KeySetView<T, Boolean> newKeySet() {
    return new KeySetView<T, Boolean>(new ConcurrentHashMap<T, Boolean>(), Boolean.TRUE);
  }

  public static <T> KeySetView<T, Boolean> newKeySet(int capacity) {
    return new KeySetView<T, Boolean>(new ConcurrentHashMap<T, Boolean>(capacity), Boolean.TRUE);
  }

  public KeySetView<K, V> keySet() {
    return new KeySetView<K, V>(this, null);
  }

  public KeySetView<K, V> keySet(V value) {
    if (value == null) throw new NullPointerException();
    return new KeySetView<K, V>(this, value);
  }

  public boolean contains(Object value) {
    return containsValue(value);
  }

  public Enumeration<K> keys() {
    return new Keys<K, V>(entrySet().iterator());
  }

  public Enumeration<V> elements() {
    return new Values<K, V>(entrySet().iterator());
  }

  private static class Keys<K, V> implements Enumeration<K> {
    private final Iterator<Map.Entry<K, V>> each;

    Keys(Iterator<Map.Entry<K, V>> each) {
      this.each = each;
    }

    public boolean hasMoreElements() {
      return each.hasNext();
    }

    public K nextElement() {
      return each.next().getKey();
    }
  }

  private static class Values<K, V> implements Enumeration<V> {
    private final Iterator<Map.Entry<K, V>> each;

    Values(Iterator<Map.Entry<K, V>> each) {
      this.each = each;
    }

    public boolean hasMoreElements() {
      return each.hasNext();
    }

    public V nextElement() {
      return each.next().getValue();
    }
  }

  /** The keys of a map. One with a value for new keys can also add some. */
  public static class KeySetView<K, V> extends ConcurrentKeys<K, V> {
    private final ConcurrentHashMap<K, V> map;
    private final V value;

    KeySetView(ConcurrentHashMap<K, V> map, V value) {
      super(map);
      this.map = map;
      this.value = value;
    }

    public ConcurrentHashMap<K, V> getMap() {
      return map;
    }

    public V getMappedValue() {
      return value;
    }

    public boolean add(K key) {
      if (value == null) throw new UnsupportedOperationException();
      return map.putIfAbsent(key, value) == null;
    }

    public boolean addAll(Collection<K> keys) {
      if (value == null) throw new UnsupportedOperationException();
      boolean added = false;
      for (K key : keys) added |= map.putIfAbsent(key, value) == null;
      return added;
    }
  }

  public void forEach(long threshold, BiConsumer<K, V> action) {
    for (Map.Entry<K, V> entry : entrySet()) action.accept(entry.getKey(), entry.getValue());
  }

  public <U> void forEach(long threshold, BiFunction<K, V, U> change, Consumer<U> action) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry.getKey(), entry.getValue());
      if (changed != null) action.accept(changed);
    }
  }

  public <U> U search(long threshold, BiFunction<K, V, U> wanted) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U found = wanted.apply(entry.getKey(), entry.getValue());
      if (found != null) return found;
    }
    return null;
  }

  public <U> U reduce(long threshold, BiFunction<K, V, U> change, BiFunction<U, U, U> reducer) {
    U result = null;
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry.getKey(), entry.getValue());
      if (changed != null) result = result == null ? changed : reducer.apply(result, changed);
    }
    return result;
  }

  public double reduceToDouble(
      long threshold, ToDoubleBiFunction<K, V> change, double basis, DoubleBinaryOperator reducer) {
    double result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsDouble(result, change.applyAsDouble(entry.getKey(), entry.getValue()));
    }
    return result;
  }

  public long reduceToLong(
      long threshold, ToLongBiFunction<K, V> change, long basis, LongBinaryOperator reducer) {
    long result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsLong(result, change.applyAsLong(entry.getKey(), entry.getValue()));
    }
    return result;
  }

  public int reduceToInt(
      long threshold, ToIntBiFunction<K, V> change, int basis, IntBinaryOperator reducer) {
    int result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsInt(result, change.applyAsInt(entry.getKey(), entry.getValue()));
    }
    return result;
  }

  public void forEachKey(long threshold, Consumer<K> action) {
    for (Map.Entry<K, V> entry : entrySet()) action.accept(entry.getKey());
  }

  public <U> void forEachKey(long threshold, Function<K, U> change, Consumer<U> action) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry.getKey());
      if (changed != null) action.accept(changed);
    }
  }

  public <U> U searchKeys(long threshold, Function<K, U> wanted) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U found = wanted.apply(entry.getKey());
      if (found != null) return found;
    }
    return null;
  }

  public K reduceKeys(long threshold, BiFunction<K, K, K> reducer) {
    K result = null;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = result == null ? entry.getKey() : reducer.apply(result, entry.getKey());
    }
    return result;
  }

  public <U> U reduceKeys(long threshold, Function<K, U> change, BiFunction<U, U, U> reducer) {
    U result = null;
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry.getKey());
      if (changed != null) result = result == null ? changed : reducer.apply(result, changed);
    }
    return result;
  }

  public double reduceKeysToDouble(
      long threshold, ToDoubleFunction<K> change, double basis, DoubleBinaryOperator reducer) {
    double result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsDouble(result, change.applyAsDouble(entry.getKey()));
    }
    return result;
  }

  public long reduceKeysToLong(
      long threshold, ToLongFunction<K> change, long basis, LongBinaryOperator reducer) {
    long result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsLong(result, change.applyAsLong(entry.getKey()));
    }
    return result;
  }

  public int reduceKeysToInt(
      long threshold, ToIntFunction<K> change, int basis, IntBinaryOperator reducer) {
    int result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsInt(result, change.applyAsInt(entry.getKey()));
    }
    return result;
  }

  public void forEachValue(long threshold, Consumer<V> action) {
    for (Map.Entry<K, V> entry : entrySet()) action.accept(entry.getValue());
  }

  public <U> void forEachValue(long threshold, Function<V, U> change, Consumer<U> action) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry.getValue());
      if (changed != null) action.accept(changed);
    }
  }

  public <U> U searchValues(long threshold, Function<V, U> wanted) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U found = wanted.apply(entry.getValue());
      if (found != null) return found;
    }
    return null;
  }

  public V reduceValues(long threshold, BiFunction<V, V, V> reducer) {
    V result = null;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = result == null ? entry.getValue() : reducer.apply(result, entry.getValue());
    }
    return result;
  }

  public <U> U reduceValues(long threshold, Function<V, U> change, BiFunction<U, U, U> reducer) {
    U result = null;
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry.getValue());
      if (changed != null) result = result == null ? changed : reducer.apply(result, changed);
    }
    return result;
  }

  public double reduceValuesToDouble(
      long threshold, ToDoubleFunction<V> change, double basis, DoubleBinaryOperator reducer) {
    double result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsDouble(result, change.applyAsDouble(entry.getValue()));
    }
    return result;
  }

  public long reduceValuesToLong(
      long threshold, ToLongFunction<V> change, long basis, LongBinaryOperator reducer) {
    long result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsLong(result, change.applyAsLong(entry.getValue()));
    }
    return result;
  }

  public int reduceValuesToInt(
      long threshold, ToIntFunction<V> change, int basis, IntBinaryOperator reducer) {
    int result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsInt(result, change.applyAsInt(entry.getValue()));
    }
    return result;
  }

  public void forEachEntry(long threshold, Consumer<Map.Entry<K, V>> action) {
    for (Map.Entry<K, V> entry : entrySet()) action.accept(entry);
  }

  public <U> void forEachEntry(long threshold, Function<Map.Entry<K, V>, U> change, Consumer<U> action) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry);
      if (changed != null) action.accept(changed);
    }
  }

  public <U> U searchEntries(long threshold, Function<Map.Entry<K, V>, U> wanted) {
    for (Map.Entry<K, V> entry : entrySet()) {
      U found = wanted.apply(entry);
      if (found != null) return found;
    }
    return null;
  }

  public Map.Entry<K, V> reduceEntries(long threshold, BiFunction<Map.Entry<K, V>, Map.Entry<K, V>, Map.Entry<K, V>> reducer) {
    Map.Entry<K, V> result = null;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = result == null ? entry : reducer.apply(result, entry);
    }
    return result;
  }

  public <U> U reduceEntries(long threshold, Function<Map.Entry<K, V>, U> change, BiFunction<U, U, U> reducer) {
    U result = null;
    for (Map.Entry<K, V> entry : entrySet()) {
      U changed = change.apply(entry);
      if (changed != null) result = result == null ? changed : reducer.apply(result, changed);
    }
    return result;
  }

  public double reduceEntriesToDouble(
      long threshold, ToDoubleFunction<Map.Entry<K, V>> change, double basis, DoubleBinaryOperator reducer) {
    double result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsDouble(result, change.applyAsDouble(entry));
    }
    return result;
  }

  public long reduceEntriesToLong(
      long threshold, ToLongFunction<Map.Entry<K, V>> change, long basis, LongBinaryOperator reducer) {
    long result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsLong(result, change.applyAsLong(entry));
    }
    return result;
  }

  public int reduceEntriesToInt(
      long threshold, ToIntFunction<Map.Entry<K, V>> change, int basis, IntBinaryOperator reducer) {
    int result = basis;
    for (Map.Entry<K, V> entry : entrySet()) {
      result = reducer.applyAsInt(result, change.applyAsInt(entry));
    }
    return result;
  }
}
