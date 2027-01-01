package java.util.jar;

import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class JarOutputStream extends ZipOutputStream {
  private boolean started;

  public JarOutputStream(OutputStream out, Manifest manifest) throws IOException {
    super(out);
    if (manifest == null) throw new NullPointerException("man");
    putNextEntry(new ZipEntry(JarFile.MANIFEST_NAME));
    manifest.write(this);
    closeEntry();
  }

  public JarOutputStream(OutputStream out) throws IOException {
    super(out);
  }

  public void putNextEntry(ZipEntry entry) throws IOException {
    if (!started) {
      /* The first entry carries the mark of a JAR file. */
      byte[] extra = entry.getExtra();
      if (extra == null || !marked(extra)) {
        byte[] more = new byte[extra == null ? 4 : extra.length + 4];
        more[0] = -2;
        more[1] = -54;
        if (extra != null) System.arraycopy(extra, 0, more, 4, extra.length);
        entry.setExtra(more);
      }
      started = true;
    }
    super.putNextEntry(entry);
  }

  private static boolean marked(byte[] extra) {
    for (int at = 0; at + 3 < extra.length; at += 4 + (extra[at + 2] & 255 | (extra[at + 3] & 255) << 8))
      if (extra[at] == -2 && extra[at + 1] == -54) return true;
    return false;
  }
}
