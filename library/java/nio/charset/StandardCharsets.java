package java.nio.charset;

public final class StandardCharsets {
  public static final Charset US_ASCII = Charset.of(Charset.ASCII);
  public static final Charset ISO_8859_1 = Charset.of(Charset.LATIN1);
  public static final Charset UTF_8 = Charset.of(Charset.UTF8);
  public static final Charset UTF_16BE = Charset.of(Charset.UTF16BE);
  public static final Charset UTF_16LE = Charset.of(Charset.UTF16LE);
  public static final Charset UTF_16 = Charset.of(Charset.UTF16);

  private StandardCharsets() {}
}
