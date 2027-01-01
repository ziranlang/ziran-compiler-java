package java.util;

/** A map in the order in which the enum declares its constants. */
public class EnumMap<K, V> extends TreeMap<K, V> {
  public EnumMap(Class<K> type) {
    super();
  }

  public EnumMap(Map<K, V> other) {
    super(other);
  }

  public Object clone() {
    return new EnumMap<K, V>((Map<K, V>) this);
  }
}
