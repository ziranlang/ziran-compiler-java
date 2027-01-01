import java.io.*;
public class LineReaders {
  public static void main(String[] a) throws IOException {
    InputStream i = new ByteArrayInputStream(new byte[] {65, 66, 10, 67});
    BufferedReader r = new BufferedReader(new InputStreamReader(i));
    System.out.println(r.readLine() + r.readLine() + r.readLine());
    ByteArrayOutputStream o = new ByteArrayOutputStream();
    PrintStream p = new PrintStream(o);
    p.print("hey");
    System.out.println(o.size() + o.toString());
    StringWriter w = new StringWriter();
    PrintWriter q = new PrintWriter(w);
    q.printf("%d-%s", 4, "x");
    q.flush();
    System.out.println(w);
    DataOutputStream d = new DataOutputStream(o);
    d.writeInt(7);
    System.out.println(o.size());
  }
}
