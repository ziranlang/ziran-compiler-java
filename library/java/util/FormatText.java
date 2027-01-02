package java.util;

import java.util.Locale;

/** Writes values into the gaps of a pattern, each in the way that the pattern asks for. */
public final class FormatText {
  private final StringBuilder out;

  public FormatText(StringBuilder out) {
    this.out = out;
  }

  public void add(Locale locale, String pattern, Object... values) {
    int last = -1, next = -1;
    for (FormatPart part : parse(pattern)) {
      if (part.conversion == 0) {
        out.append(part.text);
      } else if (part.conversion == 'n') {
        out.append("\n");
      } else {
        Object value = null;
        if (part.conversion != '%') {
          last = part.index > 0 ? part.index - 1 : part.index < 0 ? last : ++next;
          if (last < 0 || (values != null && last >= values.length)) {
            throw new MissingFormatArgumentException(part.toString());
          }
          value = values == null ? null : values[last];
        }
        write(part, value, locale);
      }
    }
  }

  /* What String.format and the method formatted() of a text give. The compiler calls these. */
  public static String $text(String pattern, Object... values) {
    return $text(Locale.getDefault(), pattern, values);
  }

  public static String $text(Locale locale, String pattern, Object... values) {
    StringBuilder out = new StringBuilder();
    new FormatText(out).add(locale, pattern, values);
    return out.toString();
  }

  /** A pattern that waits for its values. */
  public static final class $Pattern {
    private final String pattern;

    $Pattern(String pattern) {
      this.pattern = pattern;
    }

    public String $with(Object... values) {
      return $text(pattern, values);
    }
  }

  public static $Pattern $of(String pattern) {
    return new $Pattern(pattern);
  }

  // ---- The pattern ----

  private static boolean digit(String pattern, int at) {
    return at < pattern.length() && pattern.charAt(at) >= '0' && pattern.charAt(at) <= '9';
  }

  private static boolean letter(char c) {
    return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '%';
  }

  /** The number from AT to END, or the smallest int if it is too large. */
  private static int number(String pattern, int at, int end) {
    double value = 0;
    for (int i = at; i < end; i++) value = value * 10 + (pattern.charAt(i) - '0');
    return value > Integer.MAX_VALUE ? Integer.MIN_VALUE : (int) value;
  }

  private static List<FormatPart> parse(String pattern) {
    List<FormatPart> parts = new ArrayList<FormatPart>();
    int length = pattern.length();
    for (int at = 0; at < length;) {
      int sign = pattern.indexOf('%', at);
      FormatPart part = new FormatPart();
      if (sign != at) {
        part.text = pattern.substring(at, sign < 0 ? length : sign);
        parts.add(part);
        if (sign < 0) break;
        part = new FormatPart();
      }
      at = sign + 1;
      if (at >= length) throw new UnknownFormatConversionException("%");
      int first = at, end = at;
      while (digit(pattern, end)) end++;
      if (end > at && end < length && pattern.charAt(end) == '$') {
        part.index = number(pattern, at, end);
        at = end + 1;
      }
      int flags = at;
      while (at < length && FormatPart.sign(pattern.charAt(at))) at++;
      int width = at;
      while (digit(pattern, at)) at++;
      int places = at;
      if (at + 1 < length && pattern.charAt(at) == '.' && digit(pattern, at + 1)) {
        do at++;
        while (digit(pattern, at));
      }
      char c = at < length ? pattern.charAt(at) : ' ';
      if (!letter(c)) throw new UnknownFormatConversionException(pattern.substring(first, first + 1));
      if (flags > first && part.index <= 0) throw new IllegalFormatArgumentIndexException(part.index);
      for (int i = flags; i < width; i++) part.add(pattern.charAt(i));
      if (places > width) {
        part.width = number(pattern, width, places);
        if (part.width < 0) throw new IllegalFormatWidthException(part.width);
      }
      if (at > places) {
        part.places = number(pattern, places + 1, at);
        if (part.places < 0) throw new IllegalFormatPrecisionException(part.places);
      }
      at++;
      if ((c == 't' || c == 'T') && at < length && letter(pattern.charAt(at))) {
        part.time = true;
        if (c == 'T') part.flags |= FormatPart.UPPER;
        part.conversion = pattern.charAt(at++);
      } else {
        if ("BHSCXEGA".indexOf(c) >= 0) part.flags |= FormatPart.UPPER;
        else if ("bhscxegadofn%".indexOf(c) < 0) {
          throw new UnknownFormatConversionException(String.valueOf(c));
        }
        part.conversion = Character.toLowerCase(c);
      }
      part.check();
      parts.add(part);
    }
    return parts;
  }

  // ---- Values ----

  private void write(FormatPart part, Object value, Locale locale) {
    if (part.conversion == '%') {
      put(part, "%");
    } else if (part.time) {
      if (value == null) text(part, "null");
      else if (times == null) throw new IllegalFormatConversionException(part.conversion, value.getClass());
      else text(part, times.$time(part.conversion, value, locale));
    } else if (part.conversion == 'b') {
      text(part, value == null ? "false" : value instanceof Boolean ? value.toString() : "true");
    } else if (part.conversion == 's') {
      if (value instanceof FormatSelf) {
        ((FormatSelf) value).$write(out, locale, part.flags & 7, part.width, part.places);
      } else {
        part.refuse(FormatPart.ALTERNATE);
        text(part, value == null ? "null" : value.toString());
      }
    } else if (value == null) {
      text(part, "null");
    } else if (part.conversion == 'h') {
      text(part, Integer.toHexString(value.hashCode()));
    } else if (part.conversion == 'c') {
      character(part, value);
    } else {
      number(part, value, locale);
    }
  }

  private void text(FormatPart part, String text) {
    if (part.places != -1 && part.places < text.length()) text = text.substring(0, part.places);
    put(part, part.has(FormatPart.UPPER) ? text.toUpperCase() : text);
  }

  private void put(FormatPart part, String text) {
    int missing = part.width - text.length();
    if (missing <= 0) out.append(text);
    else if (part.has(FormatPart.LEFT)) out.append(text).append(" ".repeat(missing));
    else out.append(" ".repeat(missing)).append(text);
  }

  private static IllegalFormatException wrong(FormatPart part, Object value) {
    return new IllegalFormatConversionException(part.conversion, value.getClass());
  }

  private void character(FormatPart part, Object value) {
    int point;
    if (value instanceof Character) point = ((Character) value).charValue();
    else if (value instanceof Integer || value instanceof Short || value instanceof Byte) {
      point = ((Number) value).intValue();
      if (point < 0 || point > 0x10ffff) throw new IllegalFormatCodePointException(point);
    } else {
      throw wrong(part, value);
    }
    text(part, Character.toString(point));
  }

  private void number(FormatPart part, Object value, Locale locale) {
    char kind = part.conversion;
    boolean whole = kind == 'd' || kind == 'o' || kind == 'x';
    String digits;
    if (value instanceof FormatDigits) {
      digits = ((FormatDigits) value).$digits(kind, kind == 'g' && part.places == 0 ? 1 : part.places < 0 ? 6 : part.places);
      if (digits == null) throw wrong(part, value);
      boolean minus = digits.charAt(0) == '-';
      if (minus) digits = digits.substring(1);
      if (!whole || kind == 'd') decimal(part, digits, minus, locale);
      else put(part, based(part, digits, minus));
      return;
    }
    if (whole) {
      if (!(value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte)) {
        throw wrong(part, value);
      }
      if (kind != 'd') {
        part.refuse(FormatPart.BRACKETS | FormatPart.SPACE | FormatPart.PLUS);
        boolean hex = kind == 'x';
        if (value instanceof Long) {
          long bits = ((Long) value).longValue();
          digits = hex ? Long.toHexString(bits) : Long.toOctalString(bits);
        } else {
          int bits = ((Number) value).intValue();
          if (value instanceof Short) bits &= 0xffff;
          if (value instanceof Byte) bits &= 0xff;
          digits = hex ? Integer.toHexString(bits) : Integer.toOctalString(bits);
        }
        put(part, based(part, digits, false));
        return;
      }
      digits = value.toString();
      boolean minus = digits.charAt(0) == '-';
      decimal(part, minus ? digits.substring(1) : digits, minus, locale);
      return;
    }
    if (!(value instanceof Double || value instanceof Float)) throw wrong(part, value);
    double real = ((Number) value).doubleValue();
    if (real != real) {
      put(part, part.has(FormatPart.UPPER) ? "NAN" : "NaN");
      return;
    }
    boolean minus = real < 0 || (real == 0 && 1 / real < 0);
    real = Math.abs(real);
    if (real > Double.MAX_VALUE) {
      put(part, signs(part, part.has(FormatPart.UPPER) ? "INFINITY" : "Infinity", minus));
    } else if (kind == 'a') {
      put(part, signs(part, hex(part, real, minus), minus));
    } else {
      decimal(part, real(real, kind, part.places < 0 ? 6 : part.places), minus, locale);
    }
  }

  private static String signs(FormatPart part, String digits, boolean minus) {
    if (minus) return part.has(FormatPart.BRACKETS) ? "(" + digits + ")" : "-" + digits;
    return part.has(FormatPart.PLUS) ? "+" + digits : part.has(FormatPart.SPACE) ? " " + digits : digits;
  }

  /** A whole number in the base 8 or 16. */
  private static String based(FormatPart part, String digits, boolean minus) {
    boolean hex = part.conversion == 'x';
    String head = part.has(FormatPart.ALTERNATE) ? hex ? "0x" : "0" : "";
    if (part.has(FormatPart.ZERO)) {
      int signs = minus ? part.has(FormatPart.BRACKETS) ? 2 : 1 : part.has(FormatPart.PLUS) || part.has(FormatPart.SPACE) ? 1 : 0;
      digits = zeros(digits, part.width - head.length() - signs);
    }
    String all = signs(part, head + digits, minus);
    return part.has(FormatPart.UPPER) ? all.toUpperCase() : all;
  }

  private static String zeros(String digits, int width) {
    return digits.length() < width ? "0".repeat(width - digits.length()) + digits : digits;
  }

  /** Writes digits with a point and perhaps an exponent, in the way of the language. */
  private void decimal(FormatPart part, String digits, boolean minus, Locale locale) {
    int end = digits.indexOf('e');
    String tail = end < 0 ? "" : digits.substring(end);
    String head = end < 0 ? digits : digits.substring(0, end);
    int point = head.indexOf('.');
    if (point < 0 && part.places == 0 && part.has(FormatPart.ALTERNATE)) {
      point = head.length();
      head += '.';
    }
    String symbols = locale == null ? ".,0" : symbols(locale);
    if (part.has(FormatPart.GROUP)) {
      for (int i = (point < 0 ? head.length() : point) - 3; i > 0; i -= 3) {
        head = head.substring(0, i) + ',' + head.substring(i);
      }
    }
    if (part.has(FormatPart.ZERO)) {
      int signs = minus ? part.has(FormatPart.BRACKETS) ? 2 : 1 : part.has(FormatPart.PLUS) || part.has(FormatPart.SPACE) ? 1 : 0;
      head = zeros(head, part.width - tail.length() - signs);
    }
    if (!symbols.equals(".,0")) {
      head = spoken(head, symbols);
      tail = spoken(tail, symbols);
    }
    String all = signs(part, head + tail, minus);
    put(part, part.has(FormatPart.UPPER) ? all.toUpperCase() : all);
  }

  /** The digits with the SYMBOLS of a language: its point, what groups digits, and its zero. */
  private static String spoken(String digits, String symbols) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < digits.length(); i++) {
      char c = digits.charAt(i);
      out.append(c == '.' ? symbols.charAt(0) : c == ',' ? symbols.charAt(1)
          : c >= '0' && c <= '9' ? (char) (symbols.charAt(2) + (c - '0')) : c);
    }
    return out.toString();
  }

  private static String known = "", knownSymbols = ".,0";

  private static native String textSymbols(String language);

  private static String symbols(Locale locale) {
    String language = locale.toLanguageTag();
    if (!language.equals(known)) {
      knownSymbols = textSymbols(language);
      known = language;
    }
    return knownSymbols;
  }

  // ---- Digits ----

  /** DIGITS with the point after POINT of them, rounded up from 5 to PLACES behind it. */
  private static String rounded(String digits, int point, int places) {
    if (point < 1) {
      digits = "0".repeat(1 - point) + digits;
      point = 1;
    }
    int end = point + places;
    if (digits.length() <= end) {
      digits += "0".repeat(end - digits.length());
    } else {
      boolean up = digits.charAt(end) >= '5';
      digits = digits.substring(0, end);
      if (up) {
        int i = end - 1;
        while (i >= 0 && digits.charAt(i) == '9') i--;
        String tail = "0".repeat(end - 1 - i);
        if (i < 0) {
          digits = "1" + tail;
          point++;
        } else {
          digits = digits.substring(0, i) + (char) (digits.charAt(i) + 1) + tail;
        }
      }
    }
    return places > 0 ? digits.substring(0, point) + '.' + digits.substring(point) : digits;
  }

  /** The digits of a number that is not negative, for %f, %e and %g. */
  private static String real(double value, char kind, int places) {
    String text = Double.toString(value);
    int e = text.indexOf('E');
    String head = e < 0 ? text : text.substring(0, e);
    int point = head.indexOf('.');
    String digits = head.substring(0, point) + head.substring(point + 1);
    if (e > 0) point += Integer.parseInt(text.substring(e + 1));
    if (kind == 'f') return rounded(digits, point, places);
    int first = 0;
    while (first < digits.length() - 1 && digits.charAt(first) == '0') first++;
    digits = digits.substring(first);
    point = value == 0 ? 1 : point - first;
    if (kind == 'g') {
      if (places == 0) places = 1;
      int power = point - (rounded(digits, 1, places - 1).startsWith("10") ? 0 : 1);
      if (value == 0) return rounded(digits, 1, places - 1);
      if (power >= -4 && power < places) return rounded(digits, point, places - power - 1);
      places--;
    }
    String out = rounded(digits, 1, places);
    int power = point - 1;
    if (out.startsWith("10")) {
      power++;
      out = rounded("1", 1, places);
    }
    int size = Math.abs(power);
    return out + (power < 0 ? "e-" : "e+") + (size < 10 ? "0" : "") + size;
  }

  /** The digits of a number in the base 16 with an exponent of 2, for %a. */
  private static String hex(FormatPart part, double value, boolean minus) {
    int places = part.places == 0 ? 1 : part.places;
    String text = Double.toHexString(value).substring(2);
    int p = text.indexOf('p');
    String digits = text.substring(0, p);
    int power = Integer.parseInt(text.substring(p + 1));
    if (places > 0 && places < 13 && value != 0) {
      if (value < Double.MIN_NORMAL) {
        String whole = Double.toHexString(value * 0x1.0p54);
        digits = whole.substring(2, whole.indexOf('p'));
        power = Integer.parseInt(whole.substring(whole.indexOf('p') + 1)) - 54;
      }
      double sign = 1 + part(digits);
      double scale = Math.pow(16, places);
      double near = Math.rint(sign * scale) / scale;
      if (near >= 2) {
        near = 1;
        power++;
      }
      String cut = Double.toHexString(near);
      digits = cut.substring(2, cut.indexOf('p'));
    }
    if (places > 0) digits += "0".repeat(Math.max(0, places - (digits.length() - 2)));
    String tail = "p" + power;
    if (part.has(FormatPart.ZERO)) {
      int signs = minus || part.has(FormatPart.PLUS) || part.has(FormatPart.SPACE) ? 1 : 0;
      digits = zeros(digits, part.width - tail.length() - 2 - signs);
    }
    String all = "0x" + digits + tail;
    return part.has(FormatPart.UPPER) ? all.toUpperCase() : all;
  }

  /** The value of the digits behind the point in the base 16. */
  private static double part(String digits) {
    double value = 0;
    for (int i = digits.length(); i-- > 2;) value = (value + Character.digit(digits.charAt(i), 16)) / 16;
    return value;
  }

  // ---- Dates ----

  /** Writes dates and times. It is there only in a program whose patterns ask for some. */
  public interface $Times {
    String $time(char conversion, Object value, Locale locale);
  }

  public static $Times times;
}
