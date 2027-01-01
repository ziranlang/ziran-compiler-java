import java.nio.*;
import java.nio.charset.*;
import java.util.*;

public class CharsetCoders {
  static void t(String name, java.util.concurrent.Callable<Object> c) {
    try {
      System.out.println(name + ": " + c.call());
    } catch (Throwable e) {
      System.out.println(name + ": " + e);
    }
  }
  static String hex(ByteBuffer b) {
    StringBuilder s = new StringBuilder();
    for (int i = b.position(); i < b.limit(); i++)
      s.append(String.format("%02x", b.get(i)));
    return s + "/" + b.capacity();
  }
  public static void main(String[] args) throws Exception {
    String text = "aé€🌱\ud800z";
    for (String n : new String[] {"UTF-8", "ISO-8859-1", "US-ASCII", "UTF-16",
             "UTF-16BE", "UTF-16LE", "UTF-32", "UTF-32LE"}) {
      Charset c = Charset.forName(n);
      ByteBuffer b = c.encode(text);
      System.out.println(c + " " + hex(b) + " " + c.decode(b.duplicate()) + " "
          + c.canEncode() + c.isRegistered() + " " + c.newEncoder().maxBytesPerChar()
          + " " + c.newDecoder().averageCharsPerByte());
      t("report", () -> c.newEncoder().encode(CharBuffer.wrap(text)));
      t("can",
          ()
              -> c.newEncoder().canEncode('é') + " " + c.newEncoder().canEncode("€")
              + " " + c.newEncoder().canEncode('\ud800'));
      byte[] odd = {65, (byte) 0xc3, 66, (byte) 0xe2, (byte) 0x82, 67, (byte) 0xf0,
          (byte) 0x9f, (byte) 0x98};
      System.out.println(c.decode(ByteBuffer.wrap(odd)).toString().length());
      t("strict", () -> c.newDecoder().decode(ByteBuffer.wrap(odd)));
    }
    t("unknown", () -> Charset.forName("nope"));
    t("illegal", () -> Charset.forName("a b"));
    t("illegal2", () -> Charset.isSupported(""));
    t("null", () -> Charset.forName(null));
    System.out.println(Charset.forName("latin1") == StandardCharsets.ISO_8859_1);
    System.out.println(StandardCharsets.UTF_8.aliases().contains("UTF8") + " "
        + new TreeSet<>(StandardCharsets.US_ASCII.aliases()));
    CharsetDecoder d = StandardCharsets.UTF_8.newDecoder();
    ByteBuffer in = ByteBuffer.wrap("héllo€🌱".getBytes(StandardCharsets.UTF_8));
    CharBuffer out = CharBuffer.allocate(3);
    StringBuilder all = new StringBuilder();
    CoderResult r;
    do {
      r = d.decode(in, out, true);
      out.flip();
      all.append(out);
      out.clear();
      System.out.println(r + " " + in);
    } while (r.isOverflow());
    System.out.println(all + " " + d.flush(out));
    t("state", () -> d.decode(in, out, false));
    t("state2", () -> StandardCharsets.UTF_8.newDecoder().flush(out));
    ByteBuffer part = ByteBuffer.wrap(new byte[] {65, (byte) 0xe2, (byte) 0x82});
    CharsetDecoder p = StandardCharsets.UTF_8.newDecoder();
    System.out.println(p.decode(part, out, false) + " " + part.remaining());
    System.out.println(p.decode(part, out, true));
    CharsetEncoder e = StandardCharsets.US_ASCII.newEncoder()
                           .onUnmappableCharacter(CodingErrorAction.REPLACE)
                           .replaceWith(new byte[] {'!'});
    System.out.println(hex(e.encode(CharBuffer.wrap("aéb"))));
    t("long", () -> e.replaceWith(new byte[] {1, 2}));
    t("bad", () -> e.replaceWith(new byte[] {-1}));
    t("act", () -> e.onMalformedInput(null));
    System.out.println(CoderResult.malformedForLength(2) + " "
        + (CoderResult.malformedForLength(2) == CoderResult.malformedForLength(2)) + " "
        + CoderResult.OVERFLOW);
    t("len", () -> CoderResult.UNDERFLOW.length());
    t("len0", () -> CoderResult.unmappableForLength(0));
    t("throw", () -> {
      CoderResult.unmappableForLength(3).throwException();
      return 1;
    });
    System.out.println(Charset.availableCharsets().containsKey("utf-8") + " "
        + Charset.defaultCharset());
    System.out.println(new String(new byte[] {(byte) 0xe9}, "latin1")
        + "é".getBytes(Charset.forName("UTF-16LE")).length);
    Object o = StandardCharsets.UTF_8;
    System.out.println((o instanceof Charset));
  }
}
