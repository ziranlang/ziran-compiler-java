package java.util;

import java.util.Locale;

/** Writes itself for the conversion %s. */
public interface Formattable extends FormatSelf {
  void formatTo(Formatter formatter, int flags, int width, int precision);

  default void $write(StringBuilder out, Locale locale, int flags, int width, int places) {
    formatTo(new Formatter(out, locale), flags, width, places);
  }
}
