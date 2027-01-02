package java.security;

/** What the checksums share: they take their input in blocks and add its length at the end. */
abstract class BlockDigest extends MessageDigest {
  final int size;
  private final byte[] block;
  private int filled;
  private long count;

  BlockDigest(String algorithm, int size, int block) {
    super(algorithm);
    this.size = size;
    this.block = new byte[block];
  }

  abstract void start();

  abstract void mix(byte[] bytes, int at);

  /** Byte INDEX of the result. */
  abstract byte result(int index);

  boolean littleEnd() {
    return false;
  }

  @Override
  protected int engineGetDigestLength() {
    return size;
  }

  @Override
  protected void engineUpdate(byte input) {
    count++;
    block[filled++] = input;
    if (filled == block.length) {
      mix(block, 0);
      filled = 0;
    }
  }

  @Override
  protected void engineUpdate(byte[] input, int offset, int length) {
    int end = offset + length;
    while (offset < end && filled != 0) engineUpdate(input[offset++]);
    for (; end - offset >= block.length; offset += block.length) {
      mix(input, offset);
      count += block.length;
    }
    while (offset < end) engineUpdate(input[offset++]);
  }

  @Override
  protected byte[] engineDigest() {
    long bits = count * 8;
    engineUpdate((byte) 0x80);
    int tail = block.length >> 3; // The longer blocks end with a length of 16 bytes.
    while (filled != block.length - tail) engineUpdate((byte) 0);
    for (int i = 8; i < tail; i++) engineUpdate((byte) 0);
    for (int i = 0; i < 8; i++) engineUpdate((byte) (bits >>> (littleEnd() ? i * 8 : 56 - i * 8)));
    byte[] out = new byte[size];
    for (int i = 0; i < size; i++) out[i] = result(i);
    engineReset();
    return out;
  }

  @Override
  protected void engineReset() {
    filled = 0;
    count = 0;
    start();
  }
}
