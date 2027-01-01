package java.io;

public class PipedInputStream extends InputStream {
  protected static final int PIPE_SIZE = 1024;
  protected byte[] buffer;
  protected int in = -1, out;
  boolean connected, writerClosed, readerClosed;
  Thread reader, writer;

  public PipedInputStream() {
    this(PIPE_SIZE);
  }

  public PipedInputStream(int size) {
    if (size <= 0) throw new IllegalArgumentException("Pipe Size <= 0");
    buffer = new byte[size];
  }

  public PipedInputStream(PipedOutputStream source) throws IOException {
    this(source, PIPE_SIZE);
  }

  public PipedInputStream(PipedOutputStream source, int size) throws IOException {
    this(size);
    connect(source);
  }

  public void connect(PipedOutputStream source) throws IOException {
    source.connect(this);
  }

  private void canReceive() throws IOException {
    if (!connected) throw new IOException("Pipe not connected");
    if (writerClosed || readerClosed) throw new IOException("Pipe closed");
    if (reader != null && !reader.isAlive()) throw new IOException("Read end dead");
  }

  protected synchronized void receive(int value) throws IOException {
    canReceive();
    writer = Thread.currentThread();
    if (in == out) waitForRoom();
    if (in < 0) in = out = 0;
    buffer[in++] = (byte) (value & 255);
    if (in >= buffer.length) in = 0;
  }

  synchronized void receive(byte[] data, int start, int count) throws IOException {
    canReceive();
    writer = Thread.currentThread();
    while (count > 0) {
      if (in == out) waitForRoom();
      int room = 0;
      if (out < in) room = buffer.length - in;
      else if (in < out) {
        if (in == -1) {
          in = out = 0;
          room = buffer.length;
        } else room = out - in;
      }
      if (room > count) room = count;
      System.arraycopy(data, start, buffer, in, room);
      count -= room;
      start += room;
      in += room;
      if (in >= buffer.length) in = 0;
    }
  }

  private void waitForRoom() throws IOException {
    while (in == out) {
      canReceive();
      notifyAll();
      pause();
    }
  }

  private void pause() throws IOException {
    try {
      wait(1000);
    } catch (InterruptedException stop) {
      throw new InterruptedIOException();
    }
  }

  synchronized void receivedLast() {
    writerClosed = true;
    notifyAll();
  }

  public synchronized int read() throws IOException {
    if (!connected) throw new IOException("Pipe not connected");
    if (readerClosed) throw new IOException("Pipe closed");
    if (writer != null && !writer.isAlive() && !writerClosed && in < 0) throw new IOException("Write end dead");
    reader = Thread.currentThread();
    int trials = 2;
    while (in < 0) {
      if (writerClosed) return -1;
      if (writer != null && !writer.isAlive() && --trials < 0) throw new IOException("Pipe broken");
      notifyAll();
      pause();
    }
    int value = buffer[out++] & 255;
    if (out >= buffer.length) out = 0;
    if (in == out) in = -1;
    return value;
  }

  public synchronized int read(byte[] target, int start, int count) throws IOException {
    if (target == null) throw new NullPointerException();
    Ranges.check(start, count, target.length);
    if (count == 0) return 0;
    int value = read();
    if (value < 0) return -1;
    target[start] = (byte) value;
    int done = 1;
    while (in >= 0 && count > 1) {
      int ready = Math.min((in > out ? Math.min(buffer.length, in) : buffer.length) - out, count - 1);
      System.arraycopy(buffer, out, target, start + done, ready);
      out += ready;
      done += ready;
      count -= ready;
      if (out >= buffer.length) out = 0;
      if (in == out) in = -1;
    }
    return done;
  }

  public synchronized int available() throws IOException {
    return in < 0 ? 0 : in == out ? buffer.length : in > out ? in - out : in + buffer.length - out;
  }

  public void close() throws IOException {
    readerClosed = true;
    synchronized (this) {
      in = -1;
    }
  }
}
