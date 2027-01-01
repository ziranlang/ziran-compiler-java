public class QualifiedTypes {
  static java.util.List<String> a(java.util.List<String> x, java.io.File f) {
    return x;
  }
  static byte[] rest(java.nio.ByteBuffer buffer) {
    return new byte[buffer.remaining()];
  }
  java.nio.ByteBuffer held;
  static java.nio.file.Path[] many() {
    return new java.nio.file.Path[2];
  }
  static java.nio.ByteBuffer made() {
    return java.nio.ByteBuffer.allocate(4);
  }
  public static void main(String[] args) {
    System.out.println(a(java.util.List.of("x"), null) + " "
        + rest(java.nio.ByteBuffer.allocate(3)).length + many().length
        + made().capacity());
  }
}
