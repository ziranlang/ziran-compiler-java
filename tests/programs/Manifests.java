import java.io.*;
import java.util.jar.*;
public class Manifests {
  public static void main(String[] a) {
    for (String s :
        new String[] {"A: b", "A: b\nnonsense", "A: b\nC: d", "A: b\n\nName: x\nQ: z",
            "nonsense\n", "A: b\nnonsense\n", "", "\n", "A: b\r\rName: y\r\rB: c\r",
            "A:b\n", ": b\n", "A B: c\n", "A: b\n\nC: d", " x\n", "A: b\n c\n\n d\n"}) {
      try {
        Manifest m = new Manifest(new ByteArrayInputStream(s.getBytes()));
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        System.out.print(s.replace("\n", "\\n").replace("\r", "\\r") + " -> "
            + m.getMainAttributes().size() + " " + m.getEntries().keySet()
            + m.getMainAttributes().getValue("A"));
        m.write(o);
        System.out.println(" " + o.toString().replace("\r\n", "|"));
      } catch (IOException e) {
        System.out.println(
            s.replace("\n", "\\n").replace("\r", "\\r") + " !! " + e.getMessage());
      }
    }
  }
}
