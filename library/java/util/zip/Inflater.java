package java.util.zip;

import java.nio.ByteBuffer;

public class Inflater {
  private final int[] moved = new int[2];
  private double stream, taken, made;
  private byte[] input = ZipStreams.NONE;
  private int at, end;
  private boolean finished, asks, pending;

  public Inflater(boolean nowrap) {
    stream = ZipStreams.zipOpen(0, 0, 0, nowrap ? 1 : 0);
  }

  public Inflater() {
    this(false);
  }

  private void open() {
    if (stream == 0) throw new NullPointerException("Inflater has been closed");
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

  public void setDictionary(byte[] data, int start, int count) {
    ZipStreams.range(data, start, count);
    open();
    if (ZipStreams.zipDictionary(stream, data, start, count) != ZipStreams.OK) throw new IllegalArgumentException();
    asks = false;
  }

  public void setDictionary(byte[] data) {
    setDictionary(data, 0, data.length);
  }

  public void setDictionary(ByteBuffer data) {
    setDictionary(ZipStreams.rest(data));
  }

  public int getRemaining() {
    return end - at;
  }

  public boolean needsInput() {
    return at >= end;
  }

  public boolean needsDictionary() {
    return asks;
  }

  public boolean finished() {
    return finished;
  }

  public int inflate(byte[] target, int start, int count) throws DataFormatException {
    ZipStreams.range(target, start, count);
    open();
    int status = ZipStreams.zipStep(stream, input, at, end - at, target, start, count, 0, moved);
    at += moved[0];
    taken += moved[0];
    made += moved[1];
    if (status == ZipStreams.END) finished = true;
    else if (status == ZipStreams.DICTIONARY) asks = true;
    else if (status != ZipStreams.OK && status != ZipStreams.NO_ROOM) throw new DataFormatException(ZipStreams.zipProblem(stream));
    return moved[1];
  }

  public int inflate(byte[] target) throws DataFormatException {
    return inflate(target, 0, target.length);
  }

  public int inflate(ByteBuffer target) throws DataFormatException {
    byte[] room = new byte[target.remaining()];
    int count = inflate(room, 0, room.length);
    target.put(room, 0, count);
    return count;
  }

  public int getAdler() {
    open();
    return (int) (long) ZipStreams.zipAdler(stream);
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
    ZipStreams.zipReset(stream);
    input = ZipStreams.NONE;
    at = end = 0;
    finished = asks = false;
    taken = made = 0;
  }

  public void end() {
    if (stream != 0) ZipStreams.zipClose(stream);
    stream = 0;
    input = ZipStreams.NONE;
    at = end = 0;
  }
}
