package java.util.jar;

import java.io.IOException;
import java.util.zip.ZipEntry;

public class JarEntry extends ZipEntry {
  Manifest manifest;

  public JarEntry(String name) {
    super(name);
  }

  public JarEntry(ZipEntry entry) {
    super(entry);
  }

  public JarEntry(JarEntry entry) {
    super(entry);
    manifest = entry.manifest;
  }

  public Attributes getAttributes() throws IOException {
    return manifest == null ? null : manifest.getAttributes(getName());
  }

  /** Nothing here signs an archive. */
  public Object[] getCertificates() {
    return null;
  }

  public Object[] getCodeSigners() {
    return null;
  }

  public String getRealName() {
    return getName();
  }
}
