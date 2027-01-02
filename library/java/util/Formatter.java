package java.util;

import java.io.Closeable;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.Flushable;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;
import java.util.Locale;
import java.util.Objects;

/** Writes values into the gaps of a pattern, each in the way that the pattern asks for. */
public final class Formatter implements Closeable, Flushable {
  /** How %g writes a BigDecimal. */
  public enum BigDecimalLayoutForm {
    SCIENTIFIC,
    DECIMAL_FLOAT
  }

  private Appendable out;
  private final Locale locale;
  private IOException failure;

  public Formatter() {
    this(Locale.getDefault(), new StringBuilder());
  }

  public Formatter(Appendable out) {
    this(Locale.getDefault(), out == null ? new StringBuilder() : out);
  }

  public Formatter(Locale locale) {
    this(locale, new StringBuilder());
  }

  public Formatter(Appendable out, Locale locale) {
    this(locale, out == null ? new StringBuilder() : out);
  }

  private Formatter(Locale locale, Appendable out) {
    this.locale = locale;
    this.out = out;
  }

  public Formatter(PrintStream stream) {
    this(Locale.getDefault(), (Appendable) Objects.requireNonNull(stream));
  }

  public Formatter(OutputStream stream) {
    this(Locale.getDefault(), new OutputStreamWriter(stream));
  }

  public Formatter(OutputStream stream, String charset) throws UnsupportedEncodingException {
    this(Locale.getDefault(), new OutputStreamWriter(stream, charset));
  }

  public Formatter(OutputStream stream, String charset, Locale locale) throws UnsupportedEncodingException {
    this(locale, new OutputStreamWriter(stream, charset));
  }

  public Formatter(OutputStream stream, Charset charset, Locale locale) {
    this(locale, new OutputStreamWriter(stream, charset));
  }

  public Formatter(String file) throws FileNotFoundException {
    this(new FileOutputStream(file));
  }

  public Formatter(String file, String charset) throws FileNotFoundException, UnsupportedEncodingException {
    this(new FileOutputStream(file), charset);
  }

  public Formatter(String file, String charset, Locale locale)
      throws FileNotFoundException, UnsupportedEncodingException {
    this(new FileOutputStream(file), charset, locale);
  }

  public Formatter(String file, Charset charset, Locale locale) throws IOException {
    this(new FileOutputStream(file), charset, locale);
  }

  public Formatter(File file) throws FileNotFoundException {
    this(new FileOutputStream(file));
  }

  public Formatter(File file, String charset) throws FileNotFoundException, UnsupportedEncodingException {
    this(new FileOutputStream(file), charset);
  }

  public Formatter(File file, String charset, Locale locale)
      throws FileNotFoundException, UnsupportedEncodingException {
    this(new FileOutputStream(file), charset, locale);
  }

  public Formatter(File file, Charset charset, Locale locale) throws IOException {
    this(new FileOutputStream(file), charset, locale);
  }

  private void checkOpen() {
    if (out == null) throw new FormatterClosedException();
  }

  public Locale locale() {
    checkOpen();
    return locale;
  }

  public Appendable out() {
    checkOpen();
    return out;
  }

  public String toString() {
    checkOpen();
    return out.toString();
  }

  public void flush() {
    checkOpen();
    if (out instanceof Flushable) {
      try {
        ((Flushable) out).flush();
      } catch (IOException e) {
        failure = e;
      }
    }
  }

  public void close() {
    if (out == null) return;
    try {
      if (out instanceof Closeable) ((Closeable) out).close();
    } catch (IOException e) {
      failure = e;
    } finally {
      out = null;
    }
  }

  public IOException ioException() {
    return failure;
  }

  public Formatter format(String pattern, Object... values) {
    return format(locale, pattern, values);
  }

  public Formatter format(Locale locale, String pattern, Object... values) {
    checkOpen();
    if (out instanceof StringBuilder) {
      new FormatText((StringBuilder) out).add(locale, pattern, values);
      return this;
    }
    StringBuilder text = new StringBuilder();
    try {
      new FormatText(text).add(locale, pattern, values);
    } finally {
      try {
        out.append(text);
      } catch (IOException e) {
        failure = e;
      }
    }
    return this;
  }
}
