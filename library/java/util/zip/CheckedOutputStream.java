package java.util.zip;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class CheckedOutputStream extends FilterOutputStream {
  private final Checksum sum;

  public CheckedOutputStream(OutputStream out, Checksum sum) {
    super(out);
    this.sum = sum;
  }

  public void write(int value) throws IOException {
    out.write(value);
    sum.update(value);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    out.write(data, start, count);
    sum.update(data, start, count);
  }

  public Checksum getChecksum() {
    return sum;
  }
}
