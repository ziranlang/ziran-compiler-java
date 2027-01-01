import java.io.*;
import java.net.*;
public class Addresses {
  public static void main(String[] a) throws Exception {
    URI u = URI.create("file:///var/data/a%20b");
    System.out.println(u.getScheme() + "|" + u.getPath() + "|" + u.isOpaque() + "|"
        + u.isAbsolute() + "|" + u.getRawAuthority() + "|" + u.getRawFragment() + "|"
        + u.getRawQuery());
    System.out.println(new File(u).getPath() + new File("/a b").toURI() + " "
        + new File("/tmp").toURI().toURL());
  }
}
