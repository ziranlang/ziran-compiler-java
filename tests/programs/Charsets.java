import java.io.*;
import java.nio.charset.StandardCharsets;
public class Charsets {
  static byte[] write(String text, String name) throws IOException { ByteArrayOutputStream out = new ByteArrayOutputStream(); OutputStreamWriter w = new OutputStreamWriter(out, name); w.write(text); w.write('!'); w.append("end", 1, 2); w.flush(); w.close(); return out.toByteArray(); }
  static String read(byte[] bytes, String name) throws IOException { Reader r = new InputStreamReader(new ByteArrayInputStream(bytes), name); StringBuilder b = new StringBuilder(); int c; while ((c = r.read()) >= 0) b.append((char) c); return b.toString(); }
  public static void main(String[] args) throws IOException {
    String text = "aé€\uD83D\uDE00z";
    for (String name : new String[] {"UTF-8", "ISO-8859-1", "US-ASCII", "UTF-16", "UTF-16BE", "utf-16le"}) {
      byte[] b = write(text, name);
      int sum = 0;
      for (byte v : b) sum = sum * 31 + v;
      String back = read(b, name);
      System.out.println(name + " " + b.length + " " + sum + " " + back.length() + " " + back.equals(text + "!n"));
    }
    for (byte[] bad : new byte[][] {{(byte) 0xC3}, {(byte) 0xE2, (byte) 0x82, 65}, {(byte) 0xFF, 66}, {(byte) 0xED, (byte) 0xA0, (byte) 0x80}, {(byte) 0xF0, (byte) 0x9F, (byte) 0x98}}) { String s = read(bad, "UTF8"); StringBuilder out = new StringBuilder(); for (int i = 0; i < s.length(); i++) out.append((int) s.charAt(i)).append(' '); System.out.println(out); }
    BufferedReader lines = new BufferedReader(new InputStreamReader(new ByteArrayInputStream("one\r\ntwö\n".getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8), 4);
    String line;
    while ((line = lines.readLine()) != null) System.out.println(line + line.length());
    lines.close();
    ByteArrayOutputStream sink = new ByteArrayOutputStream();
    BufferedWriter w = new BufferedWriter(new OutputStreamWriter(sink, StandardCharsets.UTF_8));
    w.write("ü");
    w.newLine();
    w.write("b");
    w.close();
    System.out.println(sink.size() + sink.toString());
    PrintWriter p = new PrintWriter(new OutputStreamWriter(sink));
    p.print(3);
    p.println("x");
    p.flush();
    System.out.println(sink.size());
    try { new InputStreamReader(new ByteArrayInputStream(new byte[0]), "nope"); } catch (UnsupportedEncodingException e) { System.out.println("bad " + e.getMessage()); }
    InputStreamReader r = new InputStreamReader(new ByteArrayInputStream(new byte[] {65}));
    System.out.println(r.getEncoding() + r.ready() + r.read() + r.read() + r.ready());
  }
}
