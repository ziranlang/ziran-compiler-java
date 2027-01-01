package java.nio.charset;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

public class Charset implements Comparable<Charset> {
  static final int UTF8 = 0, LATIN1 = 1, ASCII = 2, UTF16 = 3, UTF16BE = 4, UTF16LE = 5, UTF32 = 6, UTF32BE = 7, UTF32LE = 8, OTHER = 9;
  /** The names of each set; the first is the one that it has. */
  private static final String[] NAMES = {
    "UTF-8 unicode-1-1-utf-8 UTF8",
    "ISO-8859-1 IBM-819 cp819 ISO_8859_1 csISOLatin1 IBM819 latin1 ISO8859-1 iso-ir-100 ISO_8859-1:1987 ISO8859_1 819 l1 ISO_8859-1 8859_1",
    "US-ASCII ascii7 ANSI_X3.4-1968 iso_646.irv:1983 ASCII iso-ir-6 cp367 ANSI_X3.4-1986 us 646 ISO646-US ISO_646.irv:1991 csASCII IBM367",
    "UTF-16 utf16 UTF_16 unicode UnicodeBig",
    "UTF-16BE ISO-10646-UCS-2 UTF_16BE UnicodeBigUnmarked X-UTF-16BE",
    "UTF-16LE X-UTF-16LE UnicodeLittleUnmarked UTF_16LE",
    "UTF-32 UTF32 UTF_32",
    "UTF-32BE X-UTF-32BE UTF_32BE",
    "UTF-32LE X-UTF-32LE UTF_32LE",
  };
  private static final Charset[] known = new Charset[NAMES.length];

  final int set;
  private final String name;
  private final String[] aliases;

  private Charset(int set) {
    this.set = set;
    String[] names = NAMES[set].split(" ");
    name = names[0];
    aliases = java.util.Arrays.copyOfRange(names, 1, names.length);
  }

  protected Charset(String name, String[] aliases) {
    legal(name);
    set = OTHER;
    this.name = name;
    this.aliases = aliases == null ? new String[0] : aliases;
  }

  static Charset of(int set) {
    if (known[set] == null) known[set] = new Charset(set);
    return known[set];
  }

  private static void legal(String name) {
    boolean good = name.length() > 0;
    for (int i = 0; good && i < name.length(); i++) {
      char c = name.charAt(i);
      good = c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || (i > 0 && "-+:._".indexOf(c) >= 0);
    }
    if (!good) throw new IllegalCharsetNameException(name);
  }

  private static Charset find(String name) {
    if (name == null) throw new IllegalArgumentException("Null charset name");
    for (int set = 0; set < NAMES.length; set++)
      for (String one : NAMES[set].split(" ")) if (one.equalsIgnoreCase(name)) return of(set);
    legal(name);
    return null;
  }

  public static boolean isSupported(String name) {
    return find(name) != null;
  }

  public static Charset forName(String name) {
    Charset found = find(name);
    if (found == null) throw new UnsupportedCharsetException(name);
    return found;
  }

  public static Charset forName(String name, Charset other) {
    Charset found = null;
    try {
      found = find(name);
    } catch (IllegalCharsetNameException error) {
      return other;
    }
    return found == null ? other : found;
  }

  public static Charset defaultCharset() {
    return of(UTF8);
  }

  public static SortedMap<String, Charset> availableCharsets() {
    SortedMap<String, Charset> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    for (int set = 0; set < NAMES.length; set++) all.put(of(set).name, of(set));
    return all;
  }

  public final String name() {
    return name;
  }

  public final Set<String> aliases() {
    Set<String> names = new LinkedHashSet<>();
    for (String alias : aliases) names.add(alias);
    return names;
  }

  public String displayName() {
    return name;
  }

  public String displayName(Object locale) {
    return name;
  }

  public final boolean isRegistered() {
    return !name.startsWith("X-") && !name.startsWith("x-");
  }

  public boolean canEncode() {
    return true;
  }

  public boolean contains(Charset other) {
    return set == other.set || other.set == ASCII || (set != ASCII && set != LATIN1);
  }

  public CharsetDecoder newDecoder() {
    return new CharsetDecoder(this);
  }

  public CharsetEncoder newEncoder() {
    return new CharsetEncoder(this);
  }

  public final CharBuffer decode(ByteBuffer bytes) {
    try {
      return newDecoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE).decode(bytes);
    } catch (CharacterCodingException error) {
      throw new Error(error);
    }
  }

  public final ByteBuffer encode(CharBuffer text) {
    try {
      return newEncoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE).encode(text);
    } catch (CharacterCodingException error) {
      throw new Error(error);
    }
  }

  public final ByteBuffer encode(String text) {
    return encode(CharBuffer.wrap(text));
  }

  public final int compareTo(Charset other) {
    return name.compareToIgnoreCase(other.name);
  }

  public final int hashCode() {
    return name.hashCode();
  }

  public final boolean equals(Object other) {
    return other instanceof Charset && name.equals(((Charset) other).name);
  }

  public final String toString() {
    return name;
  }
}
