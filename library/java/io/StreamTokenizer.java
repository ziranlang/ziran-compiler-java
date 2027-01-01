package java.io;

import java.util.Arrays;

public class StreamTokenizer {
  public static final int TT_EOF = -1, TT_EOL = '\n', TT_NUMBER = -2, TT_WORD = -3;
  private static final int NONE = -4;
  /** The kinds of a character, which one can have at the same time. */
  private static final int SPACE = 1, DIGIT = 2, LETTER = 4, QUOTE = 8, COMMENT = 16;
  /** What next holds: a character, its end, or that it is to be read, and not as a line end. */
  private static final int READ = Integer.MAX_VALUE, SKIP = Integer.MAX_VALUE - 1;

  public int ttype = NONE;
  public String sval;
  public double nval;
  private final Reader reader;
  private final InputStream input;
  private final byte[] kinds = new byte[256];
  private int next = READ, line = 1;
  private boolean again, lower, lines, slashSlash, slashStar;

  private StreamTokenizer(Reader reader, InputStream input) {
    if (reader == null && input == null) throw new NullPointerException();
    this.reader = reader;
    this.input = input;
    wordChars('a', 'z');
    wordChars('A', 'Z');
    wordChars(128 + 32, 255);
    whitespaceChars(0, ' ');
    commentChar('/');
    quoteChar('"');
    quoteChar('\'');
    parseNumbers();
  }

  @Deprecated
  public StreamTokenizer(InputStream input) {
    this(null, input);
  }

  public StreamTokenizer(Reader reader) {
    this(reader, null);
  }

  public void resetSyntax() {
    Arrays.fill(kinds, (byte) 0);
  }

  public void wordChars(int first, int last) {
    for (int c = Math.max(first, 0); c <= Math.min(last, 255); c++) kinds[c] |= LETTER;
  }

  private void set(int first, int last, int kind) {
    for (int c = Math.max(first, 0); c <= Math.min(last, 255); c++) kinds[c] = (byte) kind;
  }

  public void whitespaceChars(int first, int last) {
    set(first, last, SPACE);
  }

  public void ordinaryChars(int first, int last) {
    set(first, last, 0);
  }

  public void ordinaryChar(int c) {
    set(c, c, 0);
  }

  public void commentChar(int c) {
    set(c, c, COMMENT);
  }

  public void quoteChar(int c) {
    set(c, c, QUOTE);
  }

  public void parseNumbers() {
    for (int c = '0'; c <= '9'; c++) kinds[c] |= DIGIT;
    kinds['.'] |= DIGIT;
    kinds['-'] |= DIGIT;
  }

  public void eolIsSignificant(boolean on) {
    lines = on;
  }

  public void slashStarComments(boolean on) {
    slashStar = on;
  }

  public void slashSlashComments(boolean on) {
    slashSlash = on;
  }

  public void lowerCaseMode(boolean on) {
    lower = on;
  }

  private int read() throws IOException {
    return reader != null ? reader.read() : input.read();
  }

  private int kind(int c) {
    return c < 0 ? SPACE : c < 256 ? kinds[c] : LETTER;
  }

  /** The character after a line that ends with C. */
  private int afterLine(int c) throws IOException {
    line++;
    int after = read();
    return c == '\r' && after == '\n' ? read() : after;
  }

  private void skipLine() throws IOException {
    int c = read();
    while (c != '\n' && c != '\r' && c >= 0) c = read();
    next = c;
  }

  public int nextToken() throws IOException {
    if (again) {
      again = false;
      return ttype;
    }
    for (;;) {
      sval = null;
      int c = next < 0 ? READ : next;
      if (c == SKIP) {
        c = read();
        if (c == '\n') c = READ;
      }
      if (c == READ) c = read();
      next = READ;
      while (c >= 0 && (kind(c) & SPACE) != 0) {
        if (c == '\n' || c == '\r') {
          if (lines) {
            line++;
            if (c == '\r') next = SKIP;
            return ttype = TT_EOL;
          }
          c = afterLine(c);
        } else c = read();
      }
      if (c < 0) return ttype = TT_EOF;
      int kind = kind(c);
      if ((kind & DIGIT) != 0) return number(c);
      if ((kind & LETTER) != 0) return word(c);
      if ((kind & QUOTE) != 0) return quoted(c);
      if (c == '/' && (slashSlash || slashStar)) {
        int second = read();
        if (second == '*' && slashStar) {
          if (!skipComment()) return ttype = TT_EOF;
        } else if (second == '/' && slashSlash || (kind & COMMENT) != 0) {
          if (second >= 0) skipLine();
        } else {
          next = second;
          return ttype = '/';
        }
      } else if ((kind & COMMENT) != 0) skipLine();
      else return ttype = c;
    }
  }

  private boolean skipComment() throws IOException {
    int before = 0, c = read();
    while (c != '/' || before != '*') {
      if (c == '\n' || c == '\r') c = afterLine(c);
      if (c < 0) return false;
      before = c;
      c = read();
    }
    return true;
  }

  private int number(int c) throws IOException {
    boolean minus = c == '-';
    if (minus) {
      c = read();
      if (c != '.' && (c < '0' || c > '9')) {
        next = c;
        return ttype = '-';
      }
    }
    double value = 0, parts = 1;
    boolean point = false;
    for (;; c = read()) {
      if (c == '.' && !point) point = true;
      else if (c >= '0' && c <= '9') {
        value = value * 10 + (c - '0');
        if (point) parts *= 10;
      } else break;
    }
    next = c;
    value /= parts;
    nval = minus ? -value : value;
    return ttype = TT_NUMBER;
  }

  private int word(int c) throws IOException {
    StringBuilder text = new StringBuilder();
    do {
      text.append((char) c);
      c = read();
    } while ((kind(c) & (LETTER | DIGIT)) != 0);
    next = c;
    sval = lower ? text.toString().toLowerCase() : text.toString();
    return ttype = TT_WORD;
  }

  private static boolean octal(int c) {
    return c >= '0' && c <= '7';
  }

  private int quoted(int quote) throws IOException {
    StringBuilder text = new StringBuilder();
    int c = read();
    while (c >= 0 && c != quote && c != '\n' && c != '\r') {
      if (c != '\\') {
        text.append((char) c);
        c = read();
        continue;
      }
      c = read();
      if (octal(c)) {
        int value = 0, most = c <= '3' ? 3 : 2;
        for (int i = 0; i < most && octal(c); i++) {
          value = value * 8 + c - '0';
          c = read();
        }
        text.append((char) value);
      } else {
        int at = "abfnrtv".indexOf(c);
        text.append(at >= 0 ? "\007\b\f\n\r\t\013".charAt(at) : (char) c);
        c = read();
      }
    }
    next = c == quote ? READ : c;
    sval = text.toString();
    return ttype = quote;
  }

  public void pushBack() {
    if (ttype != NONE) again = true;
  }

  public int lineno() {
    return line;
  }

  public String toString() {
    String token;
    switch (ttype) {
      case TT_EOF:
        token = "EOF";
        break;
      case TT_EOL:
        token = "EOL";
        break;
      case TT_WORD:
        token = sval;
        break;
      case TT_NUMBER:
        token = "n=" + nval;
        break;
      case NONE:
        token = "NOTHING";
        break;
      default:
        token = ttype < 256 && (kinds[ttype] & QUOTE) != 0 ? sval : "'" + (char) ttype + "'";
    }
    return "Token[" + token + "], line " + line;
  }
}
