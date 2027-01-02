package java.io;

import java.nio.charset.Charset;
import java.util.FormatText;
import java.util.Locale;

public class PrintWriter extends Writer {
  protected Writer out;
  private final boolean autoFlush;
  private PrintStream stream;
  private boolean trouble;

  public PrintWriter(Writer out) {
    this(out, false);
  }

  public PrintWriter(Writer out, boolean autoFlush) {
    super(out);
    this.out = out;
    this.autoFlush = autoFlush;
  }

  public PrintWriter(OutputStream out) {
    this(out, false);
  }

  public PrintWriter(OutputStream out, boolean autoFlush) {
    this(new BufferedWriter(new OutputStreamWriter(out)), autoFlush);
    if (out instanceof PrintStream) stream = (PrintStream) out;
  }

  public PrintWriter(OutputStream out, boolean autoFlush, Charset charset) {
    this(new BufferedWriter(new OutputStreamWriter(out, charset)), autoFlush);
    if (out instanceof PrintStream) stream = (PrintStream) out;
  }

  public PrintWriter(String file) throws FileNotFoundException {
    this(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file))), false);
  }

  public PrintWriter(String file, String charset) throws FileNotFoundException, UnsupportedEncodingException {
    this(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), charset)), false);
  }

  public PrintWriter(String file, Charset charset) throws IOException {
    this(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), charset)), false);
  }

  public PrintWriter(File file) throws FileNotFoundException {
    this(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file))), false);
  }

  public PrintWriter(File file, String charset) throws FileNotFoundException, UnsupportedEncodingException {
    this(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), charset)), false);
  }

  public PrintWriter(File file, Charset charset) throws IOException {
    this(new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), charset)), false);
  }

  private void open() throws IOException {
    if (out == null) throw new IOException("Stream closed");
  }

  public void flush() {
    try {
      open();
      out.flush();
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void close() {
    try {
      if (out != null) {
        out.close();
        out = null;
      }
    } catch (IOException error) {
      trouble = true;
    }
  }

  public boolean checkError() {
    if (out != null) flush();
    if (out instanceof PrintWriter) return ((PrintWriter) out).checkError();
    if (stream != null) return stream.checkError();
    return trouble;
  }

  protected void setError() {
    trouble = true;
  }

  protected void clearError() {
    trouble = false;
  }

  public void write(int unit) {
    try {
      open();
      out.write(unit);
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void write(char[] data, int start, int count) {
    try {
      open();
      out.write(data, start, count);
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void write(char[] data) {
    write(data, 0, data.length);
  }

  public void write(String text, int start, int count) {
    try {
      open();
      out.write(text, start, count);
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void write(String text) {
    write(text, 0, text.length());
  }

  public void print(boolean value) {
    write(String.valueOf(value));
  }

  public void print(char value) {
    write(value);
  }

  public void print(int value) {
    write(String.valueOf(value));
  }

  public void print(long value) {
    write(String.valueOf(value));
  }

  public void print(float value) {
    write(String.valueOf(value));
  }

  public void print(double value) {
    write(String.valueOf(value));
  }

  public void print(char[] value) {
    write(value);
  }

  public void print(String value) {
    write(String.valueOf(value));
  }

  public void print(Object value) {
    write(String.valueOf(value));
  }

  public void println() {
    try {
      open();
      out.write("\n");
      if (autoFlush) out.flush();
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void println(boolean value) {
    print(value);
    println();
  }

  public void println(char value) {
    print(value);
    println();
  }

  public void println(int value) {
    print(value);
    println();
  }

  public void println(long value) {
    print(value);
    println();
  }

  public void println(float value) {
    print(value);
    println();
  }

  public void println(double value) {
    print(value);
    println();
  }

  public void println(char[] value) {
    print(value);
    println();
  }

  public void println(String value) {
    print(value);
    println();
  }

  public void println(Object value) {
    String text = String.valueOf(value);
    print(text);
    println();
  }

  public PrintWriter printf(String format, Object... values) {
    return format(format, values);
  }

  public PrintWriter printf(Locale locale, String format, Object... values) {
    return format(locale, format, values);
  }

  public PrintWriter format(String format, Object... values) {
    try {
      open();
      out.write(FormatText.$text(format, values));
      if (autoFlush) out.flush();
    } catch (IOException error) {
      trouble = true;
    }
    return this;
  }

  public PrintWriter format(Locale locale, String format, Object... values) {
    try {
      open();
      out.write(FormatText.$text(locale, format, values));
      if (autoFlush) out.flush();
    } catch (IOException error) {
      trouble = true;
    }
    return this;
  }

  public PrintWriter append(CharSequence text) {
    write(String.valueOf(text));
    return this;
  }

  public PrintWriter append(CharSequence text, int start, int end) {
    return append(text == null ? "null".substring(start, end) : text.subSequence(start, end).toString());
  }

  public PrintWriter append(char unit) {
    write(unit);
    return this;
  }
}
