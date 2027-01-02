package java.util;

import java.util.Comparator;
import java.util.NoSuchElementException;

public class Collections {
  public static final List<Object> EMPTY_LIST = emptyList();
  public static final Set<Object> EMPTY_SET = emptySet();
  public static final Map<Object, Object> EMPTY_MAP = emptyMap();

  public static <T> void sort(List<T> list) {
    list.sort(null);
  }

  public static <T> void sort(List<T> list, Comparator<T> order) {
    list.sort(order);
  }

  public static <T> void swap(List<T> list, int a, int b) {
    list.set(a, list.set(b, list.get(a)));
  }

  public static <T> void reverse(List<T> list) {
    int b = list.size() - 1;
    for (int a = 0; a < b; a++) {
      swap(list, a, b--);
    }
  }

  public static <T> void shuffle(List<T> list) {
    shuffle(list, new Random());
  }

  public static <T> void shuffle(List<T> list, Random random) {
    for (int i = list.size(); i > 1; i--) {
      swap(list, i - 1, random.nextInt(i));
    }
  }

  public static <T> void rotate(List<T> list, int distance) {
    int size = list.size();
    if (size == 0) return;
    Object[] values = list.toArray();
    for (int i = 0; i < size; i++) {
      list.set(Math.floorMod(i + distance, size), (T) values[i]);
    }
  }

  public static <T> T min(Collection<T> values) {
    return end(values, null, -1);
  }

  public static <T> T min(Collection<T> values, Comparator<T> order) {
    return end(values, order, -1);
  }

  public static <T> T max(Collection<T> values) {
    return end(values, null, 1);
  }

  public static <T> T max(Collection<T> values, Comparator<T> order) {
    return end(values, order, 1);
  }

  private static <T> T end(Collection<T> values, Comparator<T> order, int side) {
    Iterator<T> each = values.iterator();
    if (!each.hasNext()) throw new NoSuchElementException();
    T best = each.next();
    while (each.hasNext()) {
      T next = each.next();
      int found = Sorting.compare(next, best, (Comparator<Object>) order);
      if (side < 0 ? found < 0 : found > 0) best = next;
    }
    return best;
  }

  public static <T> boolean addAll(Collection<T> target, T... values) {
    boolean changed = false;
    for (int i = 0; i < values.length; i++) {
      if (target.add(values[i])) changed = true;
    }
    return changed;
  }

  public static <T> void fill(List<T> list, T value) {
    for (int i = 0; i < list.size(); i++) {
      list.set(i, value);
    }
  }

  public static <T> int frequency(Collection<T> values, Object value) {
    int count = 0;
    Iterator<T> each = values.iterator();
    while (each.hasNext()) {
      T next = each.next();
      if (value == null ? next == null : value.equals(next)) count++;
    }
    return count;
  }

  public static <T> int binarySearch(List<T> list, T value) {
    return binarySearch(list, value, null);
  }

  public static <T> int binarySearch(List<T> list, T value, Comparator<T> order) {
    int low = 0;
    int high = list.size() - 1;
    while (low <= high) {
      int middle = (low + high) >>> 1;
      int side = Sorting.compare(list.get(middle), value, (Comparator<Object>) order);
      if (side == 0) return middle;
      if (side < 0) low = middle + 1;
      else high = middle - 1;
    }
    return -(low + 1);
  }

  public static <T> Comparator<T> reverseOrder() {
    return Sorting.reverse(null);
  }

  public static <T> Comparator<T> reverseOrder(Comparator<T> order) {
    return Sorting.reverse((Comparator<Object>) order);
  }

  public static <T> List<T> nCopies(int count, T value) {
    ArrayList<T> out = new ArrayList<T>(count);
    for (int i = 0; i < count; i++) {
      out.add(value);
    }
    out.fixed = 2;
    return out;
  }

  public static <T> List<T> emptyList() {
    return nCopies(0, null);
  }

  public static <T> List<T> singletonList(T value) {
    return nCopies(1, value);
  }

  public static <T> Set<T> emptySet() {
    return new FixedSet<T>(new HashSet<T>());
  }

  public static <T> Set<T> singleton(T value) {
    HashSet<T> set = new HashSet<T>();
    set.add(value);
    return new FixedSet<T>(set);
  }

  public static <K, V> Map<K, V> emptyMap() {
    return new FixedMap<K, V>(new HashMap<K, V>());
  }

  public static <K, V> Map<K, V> singletonMap(K key, V value) {
    HashMap<K, V> map = new HashMap<K, V>();
    map.put(key, value);
    return new FixedMap<K, V>(map);
  }

  public static <T> List<T> unmodifiableList(List<T> list) {
    return new FixedList<T>(list);
  }

  public static <T> Set<T> unmodifiableSet(Set<T> set) {
    return new FixedSet<T>(set);
  }

  public static <T> Collection<T> unmodifiableCollection(Collection<T> values) {
    return new FixedCollection<T>(values);
  }

  public static <K, V> Map<K, V> unmodifiableMap(Map<K, V> map) {
    return new FixedMap<K, V>(map);
  }

  public static <T> List<T> synchronizedList(List<T> list) {
    return list;
  }

  public static <T> Set<T> synchronizedSet(Set<T> set) {
    return set;
  }

  public static <K, V> Map<K, V> synchronizedMap(Map<K, V> map) {
    return map;
  }

  public static <T> int indexOfSubList(List<T> list, List<T> part) {
    for (int i = 0; i <= list.size() - part.size(); i++) {
      if (Sorting.same(list.subList(i, i + part.size()), part)) return i;
    }
    return -1;
  }

  public static <T> int lastIndexOfSubList(List<T> list, List<T> part) {
    for (int i = list.size() - part.size(); i >= 0; i--) {
      if (Sorting.same(list.subList(i, i + part.size()), part)) return i;
    }
    return -1;
  }

  public static <T> void copy(List<T> target, List<T> source) {
    if (source.size() > target.size()) {
      throw new IndexOutOfBoundsException("Source does not fit in dest");
    }
    for (int i = 0; i < source.size(); i++) {
      target.set(i, source.get(i));
    }
  }

  public static <T> boolean disjoint(Collection<T> a, Collection<T> b) {
    Iterator<T> each = a.iterator();
    while (each.hasNext()) {
      if (b.contains(each.next())) return false;
    }
    return true;
  }

  public static <T> boolean replaceAll(List<T> list, T old, T value) {
    boolean changed = false;
    for (int i = 0; i < list.size(); i++) {
      T own = list.get(i);
      if (old == null ? own == null : old.equals(own)) {
        list.set(i, value);
        changed = true;
      }
    }
    return changed;
  }

  public static <T> Enumeration<T> enumeration(Collection<T> values) {
    return new CursorEnumeration<T>(values.iterator());
  }

  public static <T> ArrayList<T> list(Enumeration<T> values) {
    ArrayList<T> out = new ArrayList<T>();
    while (values.hasMoreElements()) {
      out.add(values.nextElement());
    }
    return out;
  }

  public static <T> Enumeration<T> emptyEnumeration() {
    return new CursorEnumeration<T>(new ArrayList<T>(0).iterator());
  }

  public static <T> Iterator<T> emptyIterator() {
    return new ArrayList<T>(0).iterator();
  }

  public static <T> ListIterator<T> emptyListIterator() {
    return new ArrayList<T>(0).listIterator();
  }

  public static <T> SortedSet<T> emptySortedSet() {
    return new EmptyTree<T, Object>().navigableKeySet();
  }

  public static <T> NavigableSet<T> emptyNavigableSet() {
    return new EmptyTree<T, Object>().navigableKeySet();
  }

  public static <K, V> SortedMap<K, V> emptySortedMap() {
    return new EmptyTree<K, V>();
  }

  public static <K, V> NavigableMap<K, V> emptyNavigableMap() {
    return new EmptyTree<K, V>();
  }

  public static <T> SequencedCollection<T> unmodifiableSequencedCollection(SequencedCollection<T> values) {
    return new FixedSequence<T>(values);
  }

  public static <T> SequencedSet<T> unmodifiableSequencedSet(SequencedSet<T> set) {
    return new FixedSequencedSet<T>(set);
  }

  public static <T> SortedSet<T> unmodifiableSortedSet(SortedSet<T> set) {
    return new FixedSortedSet<T>(set);
  }

  public static <T> NavigableSet<T> unmodifiableNavigableSet(NavigableSet<T> set) {
    return new FixedNavigableSet<T>(set);
  }

  public static <K, V> SequencedMap<K, V> unmodifiableSequencedMap(SequencedMap<K, V> map) {
    return new FixedSequencedMap<K, V>(map);
  }

  public static <K, V> SortedMap<K, V> unmodifiableSortedMap(SortedMap<K, V> map) {
    return new FixedSortedMap<K, V>(map);
  }

  public static <K, V> NavigableMap<K, V> unmodifiableNavigableMap(NavigableMap<K, V> map) {
    return new FixedNavigableMap<K, V>(map);
  }

  public static <T> Collection<T> synchronizedCollection(Collection<T> values) {
    return values;
  }

  public static <T> SortedSet<T> synchronizedSortedSet(SortedSet<T> set) {
    return set;
  }

  public static <T> NavigableSet<T> synchronizedNavigableSet(NavigableSet<T> set) {
    return set;
  }

  public static <K, V> SortedMap<K, V> synchronizedSortedMap(SortedMap<K, V> map) {
    return map;
  }

  public static <K, V> NavigableMap<K, V> synchronizedNavigableMap(NavigableMap<K, V> map) {
    return map;
  }

  public static <T> Collection<T> checkedCollection(Collection<T> values, Class<T> type) {
    return new CheckedCollection<T>(values, type);
  }

  public static <T> Queue<T> checkedQueue(Queue<T> queue, Class<T> type) {
    return new CheckedQueue<T>(queue, type);
  }

  public static <T> List<T> checkedList(List<T> list, Class<T> type) {
    return new CheckedList<T>(list, type);
  }

  public static <T> Set<T> checkedSet(Set<T> set, Class<T> type) {
    return new CheckedSet<T>(set, type);
  }

  public static <T> SortedSet<T> checkedSortedSet(SortedSet<T> set, Class<T> type) {
    return new CheckedSortedSet<T>(set, type);
  }

  public static <T> NavigableSet<T> checkedNavigableSet(NavigableSet<T> set, Class<T> type) {
    return new CheckedNavigableSet<T>(set, type);
  }

  public static <K, V> Map<K, V> checkedMap(Map<K, V> map, Class<K> keyType, Class<V> valueType) {
    return new CheckedMap<K, V>(map, keyType, valueType);
  }

  public static <K, V> SortedMap<K, V> checkedSortedMap(
      SortedMap<K, V> map, Class<K> keyType, Class<V> valueType) {
    return new CheckedSortedMap<K, V>(map, keyType, valueType);
  }

  public static <K, V> NavigableMap<K, V> checkedNavigableMap(
      NavigableMap<K, V> map, Class<K> keyType, Class<V> valueType) {
    return new CheckedNavigableMap<K, V>(map, keyType, valueType);
  }

  public static <T> Queue<T> asLifoQueue(Deque<T> values) {
    return new LastFirstQueue<T>(values);
  }

  public static <T> Set<T> newSetFromMap(Map<T, Boolean> map) {
    return new MapSet<T>(map);
  }

  public static <T> SequencedSet<T> newSequencedSetFromMap(SequencedMap<T, Boolean> map) {
    return new SequencedMapSet<T>(map);
  }
}
