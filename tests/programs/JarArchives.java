import java.io.*;
import java.util.*;
import java.util.jar.*;
import java.util.zip.*;

public class JarArchives {
  static void t(String name, java.util.concurrent.Callable<Object> c) {
    try {
      System.out.println(name + ": " + c.call());
    } catch (Throwable e) {
      System.out.println(name + ": " + e);
    }
  }
  public static void main(String[] args) throws Exception {
    Manifest m = new Manifest();
    Attributes a = m.getMainAttributes();
    a.put(Attributes.Name.MANIFEST_VERSION, "1.0");
    a.put(Attributes.Name.MAIN_CLASS, "demo.Main");
    a.putValue("X-Long_9",
        "a very long line that has to be broken into parts because it is longer than "
        + "the seventy two bytes ä ö ü of a line");
    Attributes s = new Attributes();
    s.putValue("Sealed", "true");
    m.getEntries().put("demo/", s);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    m.write(out);
    System.out.println(out.toString("UTF-8").replace("\r\n", "|\n"));
    Manifest n = new Manifest(new ByteArrayInputStream(out.toByteArray()));
    System.out.println(n.equals(m) + " " + (n.hashCode() == m.hashCode()) + " "
        + n.getAttributes("demo/").getValue("SEALED") + " "
        + n.getMainAttributes().getValue(new Attributes.Name("x-long_9")).length());
    System.out.println(new Attributes.Name("X-Long_9").hashCode() + " "
        + new Attributes.Name("main-CLASS").equals(Attributes.Name.MAIN_CLASS) + " "
        + Attributes.Name.MAIN_CLASS);
    t("name", () -> new Attributes.Name("a b"));
    t("name2", () -> new Attributes.Name(""));
    t("all", () -> {
      a.putAll(new HashMap<>());
      return 1;
    });
    t("bad", () -> new Manifest(new ByteArrayInputStream("nonsense".getBytes())));
    t("bad2", () -> new Manifest(new ByteArrayInputStream(" x: y\n".getBytes())));
    t("bad3",
        () -> new Manifest(new ByteArrayInputStream("A: b\n\nC: d\n".getBytes())));
    for (Map.Entry<Object, Object> e : a.entrySet())
      System.out.println(e.getKey() + "=" + e.getValue());
    File file = File.createTempFile("j1x", ".jar");
    try (JarOutputStream j = new JarOutputStream(new FileOutputStream(file), m)) {
      j.putNextEntry(new JarEntry("demo/"));
      j.closeEntry();
      j.putNextEntry(new ZipEntry("demo/a.txt"));
      j.write("abc".getBytes());
      j.closeEntry();
    }
    try (JarFile j = new JarFile(file)) {
      System.out.println(j.size() + " " + j.getManifest().equals(m));
      for (Enumeration<JarEntry> e = j.entries(); e.hasMoreElements();) {
        JarEntry x = e.nextElement();
        System.out.println(x.getName() + " " + x.getRealName() + " " + x.getAttributes()
            + " " + (x.getExtra() == null));
      }
      System.out.println(j.getJarEntry("demo/").getAttributes().getValue("Sealed") + " "
          + new String(j.getInputStream(j.getEntry("demo/a.txt")).readAllBytes()));
      System.out.println(j.getJarEntry("none") + " " + j.isMultiRelease());
    }
    try (JarInputStream j = new JarInputStream(new FileInputStream(file))) {
      System.out.println(j.getManifest().getMainAttributes().size());
      JarEntry e;
      while ((e = j.getNextJarEntry()) != null)
        System.out.println(e.getName() + " " + (e.getAttributes() != null) + " "
            + j.readAllBytes().length + " " + e.getCertificates());
    }
    file.delete();
  }
}
