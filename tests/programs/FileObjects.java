import java.io.*;
import java.util.*;
public class FileObjects {
  public static void main(String[] args) throws IOException {
    File d = File.createTempFile("zxt", "dir");
    System.out.println(
        d.exists() + " " + d.delete() + " " + d.mkdirs() + " " + d.isDirectory());
    File f = new File(d, "a.txt");
    try (FileOutputStream out = new FileOutputStream(f)) {
      out.write("one\ntwo\n".getBytes("UTF-8"));
    }
    try (FileWriter w = new FileWriter(f, true)) {
      w.write("three\n");
    }
    System.out.println(f.length() + " " + f.getName() + " " + f.isFile());
    try (BufferedReader r = new BufferedReader(new FileReader(f))) {
      System.out.println(r.readLine());
    }
    String[] names = d.list();
    Arrays.sort(names);
    System.out.println(Arrays.toString(names));
    System.out.println(f.renameTo(new File(d, "b.txt")) + " " + f.exists() + " "
        + d.listFiles().length);
    try {
      new FileInputStream(f);
    } catch (FileNotFoundException e) {
      System.out.println("none");
    }
    for (File x : d.listFiles())
      x.delete();
    System.out.println(d.delete());
  }
}
