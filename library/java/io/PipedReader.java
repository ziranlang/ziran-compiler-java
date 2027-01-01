package java.io;

public class PipedReader extends Reader {
  boolean writerClosed, readerClosed, connected;
  Thread reader, writer;
  char[] buffer;
  int in = -1, out;

  public PipedReader() {
    this(1024);
  }

  public PipedReader(int size) {
    if (size <= 0) throw new IllegalArgumentException("Pipe size <= 0");
    buffer = new char[size];
  }

  public PipedReader(PipedWriter source) throws IOException {
    this(source, 1024);
  }

  public PipedReader(PipedWriter source, int size) throws IOException {
    this(size);
    connect(source);
  }

  public void connect(PipedWriter source) throws IOException {
    source.connect(this);
  }

  private void pause() throws IOException {
    try {
      wait(1000);
    } catch (InterruptedException stop) {
      throw new InterruptedIOException();
    }
  }

  synchronized void receive(int unit) throws IOException {
    if (!connected) throw new IOException("Pipe not connected");
    if (writerClosed || readerClosed) throw new IOException("Pipe closed");
    if (reader != null && !reader.isAlive()) throw new IOException("Read end dead");
    writer = Thread.currentThread();
    while (in == out) {
      if (reader != null && !reader.isAlive()) throw new IOException("Pipe broken");
      notifyAll();
      pause();
    }
    if (in < 0) in = out = 0;
    buffer[in++] = (char) unit;
    if (in >= buffer.length) in = 0;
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
    int unit = buffer[out++];
    if (out >= buffer.length) out = 0;
    if (in == out) in = -1;
    return unit;
  }

  public synchronized int read(char[] target, int start, int count) throws IOException {
    if (!connected) throw new IOException("Pipe not connected");
    if (readerClosed) throw new IOException("Pipe closed");
    if (writer != null && !writer.isAlive() && !writerClosed && in < 0) throw new IOException("Write end dead");
    if (start < 0 || start > target.length || count < 0 || start + count > target.length || start + count < 0)
      throw new IndexOutOfBoundsException();
    if (count == 0) return 0;
    int unit = read();
    if (unit < 0) return -1;
    target[start] = (char) unit;
    int done = 1;
    while (in >= 0 && --count > 0) {
      target[start + done++] = buffer[out++];
      if (out >= buffer.length) out = 0;
      if (in == out) in = -1;
    }
    return done;
  }

  public synchronized boolean ready() throws IOException {
    if (!connected) throw new IOException("Pipe not connected");
    if (readerClosed) throw new IOException("Pipe closed");
    if (writer != null && !writer.isAlive() && !writerClosed && in < 0) throw new IOException("Write end dead");
    return in >= 0;
  }

  public void close() throws IOException {
    in = -1;
    readerClosed = true;
  }
}
