package java.io;

public class PipedWriter extends Writer {
  private PipedReader sink;
  private boolean closed;

  public PipedWriter() {}

  public PipedWriter(PipedReader sink) throws IOException {
    connect(sink);
  }

  public synchronized void connect(PipedReader target) throws IOException {
    if (target == null) throw new NullPointerException();
    if (sink != null || target.connected) throw new IOException("Already connected");
    if (target.readerClosed || closed) throw new IOException("Pipe closed");
    sink = target;
    target.in = -1;
    target.out = 0;
    target.connected = true;
  }

  public void write(int unit) throws IOException {
    if (sink == null) throw new IOException("Pipe not connected");
    sink.receive(unit);
  }

  public void write(char[] data, int start, int count) throws IOException {
    if (sink == null) throw new IOException("Pipe not connected");
    if ((start | count | (start + count) | (data.length - (start + count))) < 0) throw new IndexOutOfBoundsException();
    for (int i = 0; i < count; i++) sink.receive(data[start + i]);
  }

  public synchronized void flush() throws IOException {
    if (sink == null) return;
    if (sink.readerClosed || closed) throw new IOException("Pipe closed");
    synchronized (sink) {
      sink.notifyAll();
    }
  }

  public void close() throws IOException {
    closed = true;
    if (sink != null) sink.receivedLast();
  }
}
