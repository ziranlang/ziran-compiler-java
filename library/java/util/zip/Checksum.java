package java.util.zip;

import java.nio.ByteBuffer;

public interface Checksum {
  void update(int value);

  default void update(byte[] data) {
    update(data, 0, data.length);
  }

  void update(byte[] data, int start, int count);

  default void update(ByteBuffer buffer) {
    while (buffer.hasRemaining()) update(buffer.get());
  }

  long getValue();

  void reset();
}
