import java.io.*;
public class Appendables {
  public static void main(String[] x) throws Exception {
    StringWriter a = new StringWriter(2);
    a.append("A字C", 1, 3).append('!');
    System.out.println(a);
    System.out.println(new javax.sql.rowset.serial.SerialBlob(new byte[] {65, 66})
            .getBinaryStream()
            .read());
    javax.sql.rowset.serial.SQLInputImpl q = new javax.sql.rowset.serial.SQLInputImpl(
        new Object[] {new ByteArrayInputStream(new byte[] {65, 66})},
        java.util.Map.of());
    System.out.println(q.readAsciiStream().read());
  }
}
