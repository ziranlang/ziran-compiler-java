package java.security;

/** MD5, SHA-1, SHA-224 and SHA-256, which work with words of 32 bits. */
class WordDigest extends BlockDigest {
  private static final int[] SHIFTS = {7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21};
  private static final int[] SINES = new int[64];
  private static final int[] ROOTS = new int[64];
  private static final int[] BEGIN_256 = {
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
  };
  private static final int[] BEGIN_224 = {
    0xc1059ed8, 0x367cd507, 0x3070dd17, 0xf70e5939, 0xffc00b31, 0x68581511, 0x64f98fa7, 0xbefa4fa4
  };
  private static final int[] BEGIN = {0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476, 0xc3d2e1f0};

  static {
    int prime = 2;
    for (int i = 0; i < 64; i++) {
      SINES[i] = (int) (long) (Math.abs(Math.sin(i + 1)) * 4294967296.0);
      double root = Math.cbrt(prime);
      ROOTS[i] = (int) (long) ((root - Math.floor(root)) * 4294967296.0);
      for (boolean found = false; !found; ) {
        prime++;
        found = true;
        for (int part = 2; part * part <= prime; part++) found &= prime % part != 0;
      }
    }
  }

  private final int[] state = new int[8];
  private final int[] words = new int[80];

  WordDigest(String algorithm, int size) {
    super(algorithm, size, 64);
    start();
  }

  @Override
  boolean littleEnd() {
    return size == 16;
  }

  @Override
  void start() {
    int[] begin = size == 28 ? BEGIN_224 : size == 32 ? BEGIN_256 : BEGIN;
    for (int i = 0; i < begin.length; i++) state[i] = begin[i];
  }

  @Override
  byte result(int index) {
    return (byte) (state[index >> 2] >>> (littleEnd() ? (index & 3) * 8 : 24 - (index & 3) * 8));
  }

  @Override
  void mix(byte[] bytes, int at) {
    for (int i = 0; i < 16; i++, at += 4) {
      int a = bytes[at] & 255, b = bytes[at + 1] & 255, c = bytes[at + 2] & 255, d = bytes[at + 3] & 255;
      words[i] = size == 16 ? d << 24 | c << 16 | b << 8 | a : a << 24 | b << 16 | c << 8 | d;
    }
    if (size == 16) mixMd5();
    else if (size == 20) mixSha1();
    else mixSha256();
  }

  private void mixMd5() {
    int a = state[0], b = state[1], c = state[2], d = state[3];
    for (int i = 0; i < 64; i++) {
      int mixed, from, round = i >> 4;
      if (round == 0) {
        mixed = b & c | ~b & d;
        from = i;
      } else if (round == 1) {
        mixed = d & b | ~d & c;
        from = 5 * i + 1 & 15;
      } else if (round == 2) {
        mixed = b ^ c ^ d;
        from = 3 * i + 5 & 15;
      } else {
        mixed = c ^ (b | ~d);
        from = 7 * i & 15;
      }
      int next = b + Integer.rotateLeft(a + mixed + SINES[i] + words[from], SHIFTS[round * 4 + (i & 3)]);
      a = d;
      d = c;
      c = b;
      b = next;
    }
    state[0] += a;
    state[1] += b;
    state[2] += c;
    state[3] += d;
  }

  private void mixSha1() {
    for (int i = 16; i < 80; i++) {
      words[i] = Integer.rotateLeft(words[i - 3] ^ words[i - 8] ^ words[i - 14] ^ words[i - 16], 1);
    }
    int a = state[0], b = state[1], c = state[2], d = state[3], e = state[4];
    for (int i = 0; i < 80; i++) {
      int mixed = i < 20 ? (b & c | ~b & d) + 0x5a827999
          : i < 40 ? (b ^ c ^ d) + 0x6ed9eba1
          : i < 60 ? (b & c | b & d | c & d) + 0x8f1bbcdc
          : (b ^ c ^ d) + 0xca62c1d6;
      int next = Integer.rotateLeft(a, 5) + mixed + e + words[i];
      e = d;
      d = c;
      c = Integer.rotateLeft(b, 30);
      b = a;
      a = next;
    }
    state[0] += a;
    state[1] += b;
    state[2] += c;
    state[3] += d;
    state[4] += e;
  }

  private void mixSha256() {
    for (int i = 16; i < 64; i++) {
      int near = words[i - 2], far = words[i - 15];
      words[i] = words[i - 16] + words[i - 7]
          + (Integer.rotateRight(far, 7) ^ Integer.rotateRight(far, 18) ^ far >>> 3)
          + (Integer.rotateRight(near, 17) ^ Integer.rotateRight(near, 19) ^ near >>> 10);
    }
    int a = state[0], b = state[1], c = state[2], d = state[3];
    int e = state[4], f = state[5], g = state[6], h = state[7];
    for (int i = 0; i < 64; i++) {
      int one = h + (Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25))
          + (e & f ^ ~e & g) + ROOTS[i] + words[i];
      int two = (Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22))
          + (a & b ^ a & c ^ b & c);
      h = g;
      g = f;
      f = e;
      e = d + one;
      d = c;
      c = b;
      b = a;
      a = one + two;
    }
    state[0] += a;
    state[1] += b;
    state[2] += c;
    state[3] += d;
    state[4] += e;
    state[5] += f;
    state[6] += g;
    state[7] += h;
  }
}
