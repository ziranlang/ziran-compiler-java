package java.io;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.FormatText;
import java.util.Locale;

public class PrintStream extends FilterOutputStream implements Appendable, Closeable {
  private final boolean autoFlush;
  private final int set;
  private final Charset charset;
  private boolean trouble, closing;
  /** Whether a line goes out at once, since no subclass prints it in its own way. */
  private final boolean whole = getClass() == PrintStream.class || getClass() == ConsoleStream.class;

  public PrintStream(OutputStream out) {
    this(out, false);
  }

  public PrintStream(OutputStream out, boolean autoFlush) {
    super(given(out));
    this.autoFlush = autoFlush;
    set = Encoding.UTF8;
    charset = StandardCharsets.UTF_8;
  }

  public PrintStream(OutputStream out, boolean autoFlush, String charset) throws UnsupportedEncodingException {
    super(given(out));
    this.autoFlush = autoFlush;
    set = Encoding.named(charset);
    this.charset = Charset.forName(charset);
  }

  public PrintStream(OutputStream out, boolean autoFlush, Charset charset) {
    super(given(out));
    this.autoFlush = autoFlush;
    set = Encoding.of(charset);
    this.charset = charset;
  }

  public PrintStream(String file) throws FileNotFoundException {
    this(new FileOutputStream(file), false);
  }

  public PrintStream(String file, String charset) throws FileNotFoundException, UnsupportedEncodingException {
    this(new FileOutputStream(file), false, charset);
  }

  public PrintStream(String file, Charset charset) throws IOException {
    this(new FileOutputStream(file), false, charset);
  }

  public PrintStream(File file) throws FileNotFoundException {
    this(new FileOutputStream(file), false);
  }

  public PrintStream(File file, String charset) throws FileNotFoundException, UnsupportedEncodingException {
    this(new FileOutputStream(file), false, charset);
  }

  public PrintStream(File file, Charset charset) throws IOException {
    this(new FileOutputStream(file), false, charset);
  }

  private static OutputStream given(OutputStream out) {
    if (out == null) throw new NullPointerException("Null output stream");
    return out;
  }

  private void open() throws IOException {
    if (out == null) throw new IOException("Stream closed");
  }

  public Charset charset() {
    return charset;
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
    if (closing) return;
    closing = true;
    try {
      out.close();
    } catch (IOException error) {
      trouble = true;
    }
    out = null;
  }

  public boolean checkError() {
    if (out != null) flush();
    if (out instanceof PrintStream) return ((PrintStream) out).checkError();
    return trouble;
  }

  protected void setError() {
    trouble = true;
  }

  protected void clearError() {
    trouble = false;
  }

  public void write(int value) {
    try {
      open();
      out.write(value);
      if (value == '\n' && autoFlush) out.flush();
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void write(byte[] data, int start, int count) {
    try {
      open();
      out.write(data, start, count);
      if (autoFlush) out.flush();
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void write(byte[] data) throws IOException {
    write(data, 0, data.length);
  }

  public void writeBytes(byte[] data) {
    write(data, 0, data.length);
  }

  void send(String text) {
    try {
      open();
      byte[] data = Encoding.bytes(text, set, false);
      out.write(data, 0, data.length);
      if (autoFlush && text.indexOf('\n') >= 0) out.flush();
    } catch (IOException error) {
      trouble = true;
    }
  }

  public void print(boolean value) {
    send(String.valueOf(value));
  }

  public void print(char value) {
    send(String.valueOf(value));
  }

  public void print(int value) {
    send(String.valueOf(value));
  }

  public void print(long value) {
    send(String.valueOf(value));
  }

  public void print(float value) {
    send(String.valueOf(value));
  }

  public void print(double value) {
    send(String.valueOf(value));
  }

  public void print(char[] value) {
    send(new String(value));
  }

  public void print(String value) {
    send(String.valueOf(value));
  }

  public void print(Object value) {
    send(String.valueOf(value));
  }

  public void println() {
    send("\n");
  }

  public void println(boolean value) {
    if (whole) send(value + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(char value) {
    if (whole) send(value + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(int value) {
    if (whole) send(value + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(long value) {
    if (whole) send(value + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(float value) {
    if (whole) send(value + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(double value) {
    if (whole) send(value + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(char[] value) {
    if (whole) send(new String(value) + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(String value) {
    if (whole) send(value + "\n");
    else {
      print(value);
      send("\n");
    }
  }

  public void println(Object value) {
    String text = String.valueOf(value);
    if (whole) send(text + "\n");
    else {
      print(text);
      send("\n");
    }
  }

  public PrintStream printf(String format, Object... values) {
    return format(format, values);
  }

  public PrintStream printf(Locale locale, String format, Object... values) {
    return format(locale, format, values);
  }

  public PrintStream format(String format, Object... values) {
    try {
      open();
      send(FormatText.$text(format, values));
    } catch (IOException error) {
      trouble = true;
    }
    return this;
  }

  public PrintStream format(Locale locale, String format, Object... values) {
    try {
      open();
      send(FormatText.$text(locale, format, values));
    } catch (IOException error) {
      trouble = true;
    }
    return this;
  }

  public PrintStream append(CharSequence text) {
    print(String.valueOf(text));
    return this;
  }

  public PrintStream append(CharSequence text, int start, int end) {
    return append(text == null ? "null".substring(start, end) : text.subSequence(start, end).toString());
  }

  public PrintStream append(char unit) {
    print(unit);
    return this;
  }
}
