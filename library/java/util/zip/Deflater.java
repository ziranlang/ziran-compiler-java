package java.util.zip;

import java.nio.ByteBuffer;

/** Packs bytes. All of a text goes into one piece, as long as nobody asks for what came so far. */
public class Deflater {
  public static final int DEFLATED = 8, NO_COMPRESSION = 0, BEST_SPEED = 1, BEST_COMPRESSION = 9, DEFAULT_COMPRESSION = -1;
  public static final int FILTERED = 1, HUFFMAN_ONLY = 2, DEFAULT_STRATEGY = 0;
  public static final int NO_FLUSH = 0, SYNC_FLUSH = 2, FULL_FLUSH = 3;
  private static final int FINISH = 4;

  private final boolean raw;
  private final int[] moved = new int[2];
  private int level, strategy;
  private double stream;
  private byte[] input = ZipStreams.NONE, whole = new byte[512], packed;
  private int at, end, size, given;
  /** How many of the two bytes before the data are out while the whole text is kept. */
  private int head;
  private double taken, made;
  private boolean finish, finished, ended;
  private Adler32 sum = new Adler32();

  public Deflater(int level, boolean nowrap) {
    setLevel(level);
    raw = nowrap;
  }

  public Deflater(int level) {
    this(level, false);
  }

  public Deflater() {
    this(DEFAULT_COMPRESSION, false);
  }

  private void open() {
    if (ended) throw new NullPointerException("Deflater has been closed");
  }

  public void setInput(byte[] data, int start, int count) {
    ZipStreams.range(data, start, count);
    input = data;
    at = start;
    end = start + count;
  }

  public void setInput(byte[] data) {
    setInput(data, 0, data.length);
  }

  public void setInput(ByteBuffer data) {
    setInput(ZipStreams.rest(data));
  }

  /** Packs in small steps from here on. */
  private void startStream() {
    stream = ZipStreams.zipOpen(1, level, strategy, raw ? 1 : 0);
  }

  public void setDictionary(byte[] data, int start, int count) {
    ZipStreams.range(data, start, count);
    open();
    if (stream == 0) startStream();
    if (ZipStreams.zipDictionary(stream, data, start, count) != ZipStreams.OK) throw new IllegalArgumentException();
  }

  public void setDictionary(byte[] data) {
    setDictionary(data, 0, data.length);
  }

  public void setDictionary(ByteBuffer data) {
    setDictionary(ZipStreams.rest(data));
  }

  public void setStrategy(int strategy) {
    if (strategy < 0 || strategy > 2) throw new IllegalArgumentException();
    this.strategy = strategy;
  }

  public void setLevel(int level) {
    if (level < -1 || level > 9) throw new IllegalArgumentException();
    this.level = level;
  }

  public boolean needsInput() {
    return at >= end;
  }

  public void finish() {
    finish = true;
  }

  public boolean finished() {
    return finished;
  }

  private void keep() {
    int count = end - at;
    if (size + count > whole.length) {
      byte[] more = new byte[Math.max(2 * whole.length, size + count)];
      System.arraycopy(whole, 0, more, 0, size);
      whole = more;
    }
    System.arraycopy(input, at, whole, size, count);
    if (!raw) sum.update(input, at, count);
    size += count;
    taken += count;
    at = end;
  }

  private int step(byte[] target, int start, int count, int flush) {
    int put = 0;
    while (given < size) { /* What came before the stream began. */
      if (put == count) return put;
      ZipStreams.zipStep(stream, whole, given, size - given, target, start + put, count - put, NO_FLUSH, moved);
      given += moved[0];
      made += moved[1];
      put += moved[1];
    }
    int status = ZipStreams.zipStep(stream, input, at, end - at, target, start + put, count - put, finish ? FINISH : flush, moved);
    at += moved[0];
    taken += moved[0];
    made += moved[1];
    finished = status == ZipStreams.END;
    return put + moved[1];
  }

  public int deflate(byte[] target, int start, int count, int flush) {
    ZipStreams.range(target, start, count);
    open();
    if (flush != NO_FLUSH && flush != SYNC_FLUSH && flush != FULL_FLUSH) throw new IllegalArgumentException();
    if (stream == 0 && flush != NO_FLUSH && packed == null) {
      startStream(); /* What came so far has to go out now. */
      if (head > 0) ZipStreams.zipStep(stream, ZipStreams.NONE, 0, 0, new byte[2], 0, head, NO_FLUSH, moved);
    }
    if (stream != 0) return step(target, start, count, flush);
    boolean some = at < end || finish;
    keep();
    if (!finish) {
      int put = 0;
      while (some && !raw && head < 2 && put < count) target[start + put++] = (byte) (head++ == 0 ? 120 : level == 0 || level == 1 ? 1 : level > 1 && level < 6 ? 94 : level > 6 ? 218 : 156);
      made += put;
      return put;
    }
    if (packed == null) {
      packed = ZipStreams.zipPack(whole, size, level, raw ? 1 : 0);
      given = head;
    }
    int part = Math.min(count, packed.length - given);
    System.arraycopy(packed, given, target, start, part);
    given += part;
    made += part;
    finished = given == packed.length;
    return part;
  }

  public int deflate(byte[] target, int start, int count) {
    return deflate(target, start, count, NO_FLUSH);
  }

  public int deflate(byte[] target) {
    return deflate(target, 0, target.length, NO_FLUSH);
  }

  public int deflate(ByteBuffer target, int flush) {
    byte[] room = new byte[target.remaining()];
    int count = deflate(room, 0, room.length, flush);
    target.put(room, 0, count);
    return count;
  }

  public int deflate(ByteBuffer target) {
    return deflate(target, NO_FLUSH);
  }

  public int getAdler() {
    open();
    return stream == 0 ? raw ? 1 : (int) sum.getValue() : (int) (long) ZipStreams.zipAdler(stream);
  }

  public int getTotalIn() {
    return (int) getBytesRead();
  }

  public long getBytesRead() {
    open();
    return (long) taken;
  }

  public int getTotalOut() {
    return (int) getBytesWritten();
  }

  public long getBytesWritten() {
    open();
    return (long) made;
  }

  public void reset() {
    open();
    if (stream != 0) ZipStreams.zipClose(stream);
    stream = 0;
    finish = finished = false;
    input = ZipStreams.NONE;
    packed = null;
    at = end = size = given = head = 0;
    taken = made = 0;
    sum.reset();
  }

  public void end() {
    if (stream != 0) ZipStreams.zipClose(stream);
    stream = 0;
    input = whole = packed = ZipStreams.NONE;
    at = end = 0;
    ended = true;
  }
}
