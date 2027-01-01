import java.nio.*;
import java.util.*;

public class Buffers {
  static void t(String name, java.util.concurrent.Callable<Object> c) {
    try {
      System.out.println(name + ": " + c.call());
    } catch (Throwable e) {
      System.out.println(name + ": " + e);
    }
  }
  static void show(Buffer b) {
    System.out.println(
        b + " " + b.hasArray() + b.isDirect() + b.isReadOnly() + " " + b.remaining());
  }
  public static void main(String[] args) {
    for (ByteBuffer b :
        new ByteBuffer[] {ByteBuffer.allocate(40), ByteBuffer.allocateDirect(40)}) {
      show(b);
      b.put((byte) 1)
          .putChar('é')
          .putShort((short) -2)
          .putInt(0x12345678)
          .putLong(0x123456789abcdef0L)
          .putFloat(1.5f)
          .putDouble(Math.PI);
      show(b);
      b.flip();
      System.out.println(b.get() + " " + b.getChar() + " " + b.getShort() + " "
          + Integer.toHexString(b.getInt()) + " " + Long.toHexString(b.getLong()) + " "
          + b.getFloat() + " " + b.getDouble());
      b.order(ByteOrder.LITTLE_ENDIAN);
      System.out.println(b.order() + " " + b.getInt(5) + " " + b.getLong(3) + " "
          + b.getDouble(1) + " " + b.getShort(2));
      b.putDouble(8, -0.1).putLong(16, Long.MIN_VALUE + 5);
      System.out.println(b.getDouble(8) + " " + b.getLong(16));
      b.clear();
      b.position(4);
      IntBuffer i = b.asIntBuffer();
      show(i);
      i.put(0, 77).put(new int[] {5, 6, 7}, 1, 2);
      show(i);
      System.out.println(b.getInt(4) + " " + b.getInt(8) + " " + i.order());
      show(b.asReadOnlyBuffer().asFloatBuffer());
      show(b.asCharBuffer().duplicate().limit(2));
      show(b.asLongBuffer());
      show(b.asDoubleBuffer());
      show(b.slice());
      show(b.asReadOnlyBuffer());
      ByteBuffer s = b.slice(3, 9);
      show(s);
      System.out.println(s.order());
      b.position(6);
      b.compact();
      show(b);
      b.rewind();
      System.out.println(b.hashCode() + " " + b.equals(b.duplicate()) + " "
          + b.compareTo(b.slice(0, 4)) + " " + b.mismatch(b.slice(0, 4)));
      t("array", () -> b.array().length + " " + b.arrayOffset());
      t("neg", () -> b.get(-1));
      t("big", () -> b.get(40));
      t("int", () -> b.getInt(38));
      t("pos", () -> b.position(41));
      t("pos2", () -> b.position(-1));
      t("lim", () -> b.limit(50));
      t("over", () -> b.put(new byte[41]));
      t("under", () -> b.get(new byte[41]));
      t("self", () -> b.put(b));
      t("ro", () -> b.asReadOnlyBuffer().put((byte) 1));
      t("roa", () -> b.asReadOnlyBuffer().array());
      t("mark", () -> b.reset());
      t("sl", () -> b.slice(30, 20));
      b.limit(3).position(3);
      t("end", () -> b.get());
      t("end2", () -> b.put((byte) 2));
      t("end3", () -> b.getInt());
    }
    t("alloc", () -> ByteBuffer.allocate(-1));
    t("wrap", () -> ByteBuffer.wrap(new byte[3], 2, 2));
    byte[] data = {1, 2, 3, 4, 5, 6};
    ByteBuffer w = ByteBuffer.wrap(data, 1, 4);
    show(w);
    w.put((byte) 9);
    System.out.println(Arrays.toString(data));
    data[2] = 11;
    System.out.println(w.get());
    ByteBuffer ws = w.slice();
    System.out.println(ws.arrayOffset() + " " + ws.array().length);
    FloatBuffer f = FloatBuffer.wrap(new float[] {1, 2, Float.NaN, -0f});
    show(f);
    System.out.println(f.equals(FloatBuffer.wrap(new float[] {1, 2, Float.NaN, 0f}))
        + " " + f.hashCode() + " "
        + f.compareTo(FloatBuffer.wrap(new float[] {1, 2, 3})) + " " + f.get(3) + " "
        + f.order().equals(ByteOrder.nativeOrder()));
    float[] to = new float[5];
    f.get(to, 1, 3);
    System.out.println(Arrays.toString(to) + f);
    f.get(0, to, 0, 2);
    f.put(1, to, 0, 1);
    f.rewind();
    f.put(0, FloatBuffer.wrap(new float[] {8, 9}), 1, 1);
    System.out.println(f.get() + " " + f.get());
    LongBuffer l = LongBuffer.allocate(3).put(5).put(Long.MAX_VALUE);
    l.flip();
    show(l);
    System.out.println(l.get(1) + " " + l.hashCode());
    DoubleBuffer d = DoubleBuffer.allocate(2);
    d.put(1.25).put(0, 7);
    show(d);
    System.out.println(d.get(0) + " " + Arrays.toString(d.array()));
    ShortBuffer sh = ShortBuffer.wrap(new short[] {3, 4, 5});
    sh.get();
    sh.mark();
    sh.get();
    sh.reset();
    System.out.println(sh.get() + " " + sh.position() + sh.slice() + sh);
    CharBuffer c = CharBuffer.allocate(10);
    c.put("hello").put('!').append("ab").append('c');
    c.flip();
    System.out.println(c + " " + c.length() + " " + c.charAt(1) + " "
        + c.subSequence(1, 3) + " " + c.chars().sum() + " " + c.isEmpty());
    show(c);
    CharBuffer cs = CharBuffer.wrap("some text");
    System.out.println(cs.get() + cs.toString() + cs.isReadOnly() + cs.hasArray()
        + cs.slice(1, 3) + new StringBuilder("x").append(cs)
        + String.valueOf(cs.subSequence(0, 2)));
    t("cro", () -> cs.put('a'));
    t("cov", () -> CharBuffer.allocate(2).put("abc"));
    t("cw", () -> CharBuffer.wrap("abc", 2, 5));
    t("cat", () -> cs.charAt(20));
    Object o = w;
    System.out.println((o instanceof ByteBuffer) + " " + (o instanceof Buffer) + " "
        + (o instanceof IntBuffer) + " " + (o instanceof Comparable));
    Map<ByteBuffer, String> m = new HashMap<>();
    m.put(ByteBuffer.wrap(new byte[] {1, 2}), "x");
    System.out.println(m.get(ByteBuffer.wrap(new byte[] {1, 2})));
    t("align",
        ()
            -> ByteBuffer.allocateDirect(10).alignmentOffset(3, 4) + " "
            + ByteBuffer.allocateDirect(16).position(1).alignedSlice(4));
    t("align2", () -> ByteBuffer.allocate(10).alignmentOffset(0, 16));
    t("align3", () -> ByteBuffer.allocate(10).alignmentOffset(0, 3));
    t("align4", () -> ByteBuffer.allocate(10).alignmentOffset(-1, 2));
  }
}
