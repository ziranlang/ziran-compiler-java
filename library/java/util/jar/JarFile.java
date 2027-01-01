package java.util.jar;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class JarFile extends ZipFile {
  public static final String MANIFEST_NAME = "META-INF/MANIFEST.MF";
  private Manifest manifest;

  public JarFile(String name) throws IOException {
    this(new File(name), true, ZipFile.OPEN_READ);
  }

  public JarFile(String name, boolean verify) throws IOException {
    this(new File(name), verify, ZipFile.OPEN_READ);
  }

  public JarFile(File file) throws IOException {
    this(file, true, ZipFile.OPEN_READ);
  }

  public JarFile(File file, boolean verify) throws IOException {
    this(file, verify, ZipFile.OPEN_READ);
  }

  public JarFile(File file, boolean verify, int mode) throws IOException {
    super(file, mode);
  }

  public Manifest getManifest() throws IOException {
    if (manifest == null) {
      ZipEntry entry = super.getEntry(MANIFEST_NAME);
      if (entry != null) {
        try (InputStream in = super.getInputStream(entry)) {
          manifest = new Manifest(in);
        }
      }
    }
    return manifest;
  }

  private JarEntry jarEntry(ZipEntry entry) {
    if (entry == null) return null;
    JarEntry result = new JarEntry(entry);
    try {
      result.manifest = getManifest();
    } catch (IOException error) {
      throw new RuntimeException(error);
    }
    return result;
  }

  public JarEntry getJarEntry(String name) {
    return jarEntry(super.getEntry(name));
  }

  public ZipEntry getEntry(String name) {
    return getJarEntry(name);
  }

  private List<JarEntry> all() {
    List<JarEntry> result = new ArrayList<>();
    Enumeration<? extends ZipEntry> rows = super.entries();
    while (rows.hasMoreElements()) result.add(jarEntry(rows.nextElement()));
    return result;
  }

  public Enumeration<JarEntry> entries() {
    return Collections.enumeration(all());
  }

  public Stream<JarEntry> stream() {
    return all().stream();
  }

  public Stream<JarEntry> versionedStream() {
    return all().stream();
  }

  public InputStream getInputStream(ZipEntry entry) throws IOException {
    return super.getInputStream(entry);
  }

  public final boolean isMultiRelease() {
    return false;
  }
}
