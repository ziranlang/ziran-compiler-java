package java.util.zip;

public final class CRC32C extends ByteSum {
  public CRC32C() {
    super(CASTAGNOLI);
  }
}
