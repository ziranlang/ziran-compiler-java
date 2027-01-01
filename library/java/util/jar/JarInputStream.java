package java.util.jar;

import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class JarInputStream extends ZipInputStream {
  private Manifest manifest;
  private ZipEntry first;

  public JarInputStream(InputStream in, boolean verify) throws IOException {
    super(in);
    ZipEntry entry = super.getNextEntry();
    if (entry != null && entry.getName().equalsIgnoreCase("META-INF/")) entry = super.getNextEntry();
    if (entry != null && JarFile.MANIFEST_NAME.equalsIgnoreCase(entry.getName())) {
      manifest = new Manifest(this);
      closeEntry();
      entry = super.getNextEntry();
      /* The entry was made before its attributes were known. */
      if (entry instanceof JarEntry) ((JarEntry) entry).manifest = manifest;
    }
    first = entry;
  }

  public JarInputStream(InputStream in) throws IOException {
    this(in, true);
  }

  public Manifest getManifest() {
    return manifest;
  }

  public ZipEntry getNextEntry() throws IOException {
    if (first == null) return super.getNextEntry();
    ZipEntry entry = first;
    first = null;
    return entry;
  }

  public JarEntry getNextJarEntry() throws IOException {
    return (JarEntry) getNextEntry();
  }

  protected ZipEntry createZipEntry(String name) {
    JarEntry entry = new JarEntry(name);
    entry.manifest = manifest;
    return entry;
  }
}
