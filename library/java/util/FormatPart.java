package java.util;

/** One specifier of a pattern, such as %-5.2f, or the text before it. */
final class FormatPart {
  static final int LEFT = 1, UPPER = 2, ALTERNATE = 4, PLUS = 8, SPACE = 16, ZERO = 32, GROUP = 64,
      BRACKETS = 128, PREVIOUS = 256;
  private static final String SIGNS = "-^#+ 0,(<";

  String text;
  /** The argument from 1, 0 for the next one and -1 for the same as before. */
  int index;
  int flags;
  int width = -1;
  int places = -1;
  /** 0 for a text. */
  char conversion;
  boolean time;

  boolean has(int flag) {
    return (flags & flag) != 0;
  }

  static String flags(int flags) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < SIGNS.length(); i++) {
      if (i != 1 && (flags & 1 << i) != 0) out.append(SIGNS.charAt(i));
    }
    return out.toString();
  }

  void add(char sign) {
    int flag = 1 << SIGNS.indexOf(sign);
    if (has(flag)) throw new DuplicateFormatFlagsException(flags(flag));
    flags |= flag;
    if (flag == PREVIOUS) index = -1;
  }

  static boolean sign(char c) {
    return c != '^' && SIGNS.indexOf(c) >= 0;
  }

  public String toString() {
    StringBuilder out = new StringBuilder("%");
    out.append(flags(flags));
    if (index > 0) out.append(index).append('$');
    if (width >= 0) out.append(width);
    if (places >= 0) out.append('.').append(places);
    if (time) out.append(has(UPPER) ? 'T' : 't');
    return out.append(has(UPPER) && !time ? Character.toUpperCase(conversion) : conversion).toString();
  }

  void refuse(int wrong) {
    for (int flag = ALTERNATE; flag <= BRACKETS; flag <<= 1) {
      if ((wrong & flags & flag) != 0) {
        throw new FormatFlagsConversionMismatchException(flags(flag), conversion);
      }
    }
  }

  private void noPlaces() {
    if (places != -1) throw new IllegalFormatPrecisionException(places);
  }

  private void needsWidth(int wanted) {
    if (width == -1 && (flags & wanted) != 0) throw new MissingFormatWidthException(toString());
  }

  /** What no argument can make right. */
  void check() {
    int numbers = ALTERNATE | PLUS | SPACE | ZERO | GROUP | BRACKETS;
    if (time) {
      noPlaces();
      if ("HIklMNLQpsSTzZaAbBCdeFhjmyYrRcD".indexOf(conversion) < 0) {
        throw new UnknownFormatConversionException("t" + conversion);
      }
      refuse(numbers);
      needsWidth(LEFT);
      return;
    }
    switch (conversion) {
      case 'b':
      case 'h':
        refuse(ALTERNATE);
      case 's':
        needsWidth(LEFT);
        refuse(numbers & ~ALTERNATE);
        break;
      case 'c':
        noPlaces();
        refuse(numbers);
        needsWidth(LEFT);
        break;
      case 'd':
      case 'o':
      case 'x':
        number();
        noPlaces();
        refuse(conversion == 'd' ? ALTERNATE : GROUP);
        break;
      case 'e':
      case 'f':
      case 'g':
      case 'a':
        number();
        refuse(conversion == 'e' ? GROUP : conversion == 'g' ? ALTERNATE
            : conversion == 'a' ? BRACKETS | GROUP : 0);
        break;
      case '%':
        noPlaces();
        if (flags != LEFT && flags != 0) throw new IllegalFormatFlagsException(flags(flags));
        needsWidth(LEFT);
        break;
      case 'n':
        noPlaces();
        if (width != -1) throw new IllegalFormatWidthException(width);
        if (flags != 0) throw new IllegalFormatFlagsException(flags(flags));
        break;
      default:
        throw new UnknownFormatConversionException(String.valueOf(conversion));
    }
  }

  private void number() {
    needsWidth(LEFT | ZERO);
    if ((has(PLUS) && has(SPACE)) || (has(LEFT) && has(ZERO))) {
      throw new IllegalFormatFlagsException(flags(flags));
    }
  }
}
