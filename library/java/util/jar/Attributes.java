package java.util.jar;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class Attributes implements Map<Object, Object>, Cloneable {
  protected Map<Object, Object> map;

  public Attributes() {
    this(11);
  }

  public Attributes(int size) {
    map = new LinkedHashMap<>(size);
  }

  public Attributes(Attributes other) {
    map = new LinkedHashMap<>(other.map);
  }

  public Object get(Object name) {
    return map.get(name);
  }

  public String getValue(String name) {
    return (String) map.get(new Name(name));
  }

  public String getValue(Name name) {
    return (String) map.get(name);
  }

  public Object put(Object name, Object value) {
    return map.put((Name) name, (String) value);
  }

  public String putValue(String name, String value) {
    return (String) map.put(new Name(name), value);
  }

  public Object remove(Object name) {
    return map.remove(name);
  }

  public boolean containsValue(Object value) {
    return map.containsValue(value);
  }

  public boolean containsKey(Object name) {
    return map.containsKey(name);
  }

  public void putAll(Map<?, ?> other) {
    if (!(other instanceof Attributes)) throw new ClassCastException();
    for (Map.Entry<Object, Object> entry : ((Attributes) other).map.entrySet()) put(entry.getKey(), entry.getValue());
  }

  public void clear() {
    map.clear();
  }

  public int size() {
    return map.size();
  }

  public boolean isEmpty() {
    return map.isEmpty();
  }

  public Set<Object> keySet() {
    return map.keySet();
  }

  public Collection<Object> values() {
    return map.values();
  }

  public Set<Map.Entry<Object, Object>> entrySet() {
    return map.entrySet();
  }

  public boolean equals(Object other) {
    return other instanceof Attributes && map.equals(((Attributes) other).map);
  }

  public int hashCode() {
    return map.hashCode();
  }

  public Object clone() {
    return new Attributes(this);
  }

  public static class Name {
    public static final Name MANIFEST_VERSION = new Name("Manifest-Version");
    public static final Name SIGNATURE_VERSION = new Name("Signature-Version");
    public static final Name CONTENT_TYPE = new Name("Content-Type");
    public static final Name CLASS_PATH = new Name("Class-Path");
    public static final Name MAIN_CLASS = new Name("Main-Class");
    public static final Name SEALED = new Name("Sealed");
    public static final Name EXTENSION_LIST = new Name("Extension-List");
    public static final Name EXTENSION_NAME = new Name("Extension-Name");
    public static final Name EXTENSION_INSTALLATION = new Name("Extension-Installation");
    public static final Name IMPLEMENTATION_TITLE = new Name("Implementation-Title");
    public static final Name IMPLEMENTATION_VERSION = new Name("Implementation-Version");
    public static final Name IMPLEMENTATION_VENDOR = new Name("Implementation-Vendor");
    public static final Name IMPLEMENTATION_VENDOR_ID = new Name("Implementation-Vendor-Id");
    public static final Name IMPLEMENTATION_URL = new Name("Implementation-URL");
    public static final Name SPECIFICATION_TITLE = new Name("Specification-Title");
    public static final Name SPECIFICATION_VERSION = new Name("Specification-Version");
    public static final Name SPECIFICATION_VENDOR = new Name("Specification-Vendor");
    public static final Name MULTI_RELEASE = new Name("Multi-Release");

    private final String name, key;

    public Name(String name) {
      if (name == null) throw new NullPointerException("name");
      if (name.isEmpty() || name.length() > 70) throw new IllegalArgumentException(name);
      for (int i = 0; i < name.length(); i++) {
        char c = name.charAt(i);
        if (!(c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_' || c == '-')) throw new IllegalArgumentException(name);
      }
      this.name = name;
      key = name.toUpperCase();
    }

    public boolean equals(Object other) {
      return other instanceof Name && key.equals(((Name) other).key);
    }

    public int hashCode() {
      return key.hashCode();
    }

    public String toString() {
      return name;
    }
  }
}
