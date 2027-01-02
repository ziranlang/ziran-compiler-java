package java.security;

import java.nio.ByteBuffer;

/** A checksum that nobody can aim at: MD5, SHA-1, SHA-224, SHA-256, SHA-384 or SHA-512. */
public abstract class MessageDigest {
  private final String algorithm;
  private boolean started;

  protected MessageDigest(String algorithm) {
    this.algorithm = algorithm;
  }

  public static MessageDigest getInstance(String algorithm) throws NoSuchAlgorithmException {
    String name = algorithm.toUpperCase();
    if (name.equals("MD5")) return new WordDigest(algorithm, 16);
    if (name.equals("SHA") || name.equals("SHA1") || name.equals("SHA-1")) return new WordDigest(algorithm, 20);
    if (name.equals("SHA-224")) return new WordDigest(algorithm, 28);
    if (name.equals("SHA-256")) return new WordDigest(algorithm, 32);
    if (name.equals("SHA-384")) return new LongDigest(algorithm, 48);
    if (name.equals("SHA-512")) return new LongDigest(algorithm, 64);
    throw new NoSuchAlgorithmException(algorithm + " MessageDigest not available");
  }

  /** The checksum of BYTES for a class of the library. */
  public static byte[] $sum(String algorithm, byte[] bytes) {
    try {
      return getInstance(algorithm).digest(bytes);
    } catch (NoSuchAlgorithmException error) {
      throw new IllegalStateException(error);
    }
  }

  protected abstract void engineUpdate(byte input);

  protected abstract void engineUpdate(byte[] input, int offset, int length);

  protected abstract byte[] engineDigest();

  protected abstract void engineReset();

  protected int engineGetDigestLength() {
    return 0;
  }

  public void update(byte input) {
    engineUpdate(input);
    started = true;
  }

  public void update(byte[] input) {
    engineUpdate(input, 0, input.length);
    started = true;
  }

  public void update(byte[] input, int offset, int length) {
    if (input == null) throw new IllegalArgumentException("No input buffer given");
    if (input.length - offset < length) throw new IllegalArgumentException("Input buffer too short");
    engineUpdate(input, offset, length);
    started = true;
  }

  public final void update(ByteBuffer input) {
    byte[] bytes = new byte[input.remaining()];
    input.get(bytes);
    update(bytes);
  }

  public byte[] digest() {
    byte[] out = engineDigest();
    started = false;
    return out;
  }

  public byte[] digest(byte[] input) {
    update(input);
    return digest();
  }

  public int digest(byte[] out, int offset, int length) throws DigestException {
    if (out == null) throw new IllegalArgumentException("No output buffer given");
    if (out.length - offset < length) {
      throw new IllegalArgumentException("Output buffer too small for specified offset and length");
    }
    int size = getDigestLength();
    if (length < size) throw new DigestException("Length must be at least " + size + " for " + algorithm + "digests");
    byte[] made = digest();
    System.arraycopy(made, 0, out, offset, made.length);
    return made.length;
  }

  public void reset() {
    engineReset();
    started = false;
  }

  public static boolean isEqual(byte[] a, byte[] b) {
    if (a == b) return true;
    if (a == null || b == null || a.length != b.length) return false;
    int other = 0;
    for (int i = 0; i < a.length; i++) other |= a[i] ^ b[i];
    return other == 0;
  }

  public final String getAlgorithm() {
    return algorithm;
  }

  public final int getDigestLength() {
    return engineGetDigestLength();
  }

  @Override
  public String toString() {
    return algorithm + " Message Digest from SUN, " + (started ? "<in progress>" : "<initialized>") + "\n";
  }
}
