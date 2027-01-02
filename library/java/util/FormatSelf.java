package java.util;

import java.util.Locale;

/** Something that writes itself. Only {@link Formattable} is of this kind. */
public interface FormatSelf {
  void $write(StringBuilder out, Locale locale, int flags, int width, int places);
}
