public class FloatConstants {
  static float id(float x) {
    return x;
  }
  static int i(float x) {
    return Float.floatToRawIntBits(x);
  }
  public static void main(String[] a) {
    float[] f = new float[] {
        (float) -0.0, (float) 0.0, (float) 1.25, (float) -123.456, (float) (0.0 / 0.0)};
    for (float x : f)
      System.out.println(x + " " + Float.floatToIntBits(x) + " "
          + Integer.toHexString(Float.floatToRawIntBits(x)));
    System.out.println(Float.floatToIntBits((float) -0.0) + " " + 1 / (float) -0.0 + " "
        + Float.floatToIntBits(id((float) -123.456)) + " " + 1f / id(-0f) + " " + 1f / id(-0.0f));
    double z = -0.0;
    System.out.println(
        1 / (float) z + " " + (1f / (z * 1)) + " " + Float.floatToIntBits((float) z));
    System.out.println(java.util.Arrays.hashCode(new float[] {(float) -0.0}) + " "
        + java.util.Arrays.hashCode(new float[] {(float) -123.456}) + " "
        + java.util.Arrays.hashCode(new float[] {(float) (0.0 / 0.0)}));
  }
}
