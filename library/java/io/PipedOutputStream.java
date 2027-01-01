package java.io;

public class PipedOutputStream extends OutputStream {
  private PipedInputStream sink;

  public PipedOutputStream() {}

  public PipedOutputStream(PipedInputStream sink) throws IOException {
    connect(sink);
  }

  public synchronized void connect(PipedInputStream target) throws IOException {
    if (target == null) throw new NullPointerException();
    if (sink != null || target.connected) throw new IOException("Already connected");
    sink = target;
    target.in = -1;
    target.out = 0;
    target.connected = true;
  }

  private PipedInputStream connected() throws IOException {
    if (sink == null) throw new IOException("Pipe not connected");
    return sink;
  }

  public void write(int value) throws IOException {
    connected().receive(value);
  }

  public void write(byte[] data, int start, int count) throws IOException {
    PipedInputStream target = connected();
    if (data == null) throw new NullPointerException();
    Ranges.check(start, count, data.length);
    if (count > 0) target.receive(data, start, count);
  }

  public synchronized void flush() throws IOException {
    if (sink == null) return;
    if (sink.readerClosed) throw new IOException("Pipe closed");
    synchronized (sink) {
      sink.notifyAll();
    }
  }

  public void close() throws IOException {
    if (sink != null) sink.receivedLast();
  }
}
