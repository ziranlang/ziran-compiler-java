import java.io.*;
import java.util.zip.*;
public class SyncedGzip {
  public static void main(String[] a) throws Exception {
    byte[] data = {0, 65, -1, 66, 67};
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    GZIPOutputStream w = new GZIPOutputStream(out, true);
    w.write(data, 0, 2);
    w.flush();
    System.out.println(out.size());
    w.write(data, 2, 3);
    w.close();
    System.out.println(out.size());
    GZIPInputStream in =
        new GZIPInputStream(new ByteArrayInputStream(out.toByteArray()));
    System.out.println(in.readAllBytes().length);
  }
}
