import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
class Base64Forms {
    interface Task {
        Object run() throws Exception;
    }
    static void t(String n, Task t) {
        try {
            Object o = t.run();
            System.out.println(
                n + " " + (o instanceof byte[] ? Arrays.toString((byte[]) o) : o));
        } catch (Exception e) {
            System.out.println(n + " " + e);
        }
    }
    static byte[] bytes(int n) {
        byte[] b = new byte[n];
        for (int i = 0; i < n; i++)
            b[i] = (byte) (i * 37 + 250);
        return b;
    }
    public static void main(String[] a) throws Exception {
        Base64.Encoder[] encoders = {Base64.getEncoder(), Base64.getUrlEncoder(),
            Base64.getMimeEncoder(), Base64.getMimeEncoder(10, new byte[] {'|'}),
            Base64.getEncoder().withoutPadding(), Base64.getMimeEncoder(3, new byte[0]),
            Base64.getMimeEncoder().withoutPadding()};
        for (Base64.Encoder e : encoders)
            for (int n : new int[] {0, 1, 2, 3, 4, 5, 6, 7, 57, 58, 120}) {
                String s = e.encodeToString(bytes(n));
                System.out.println(s.replace("\r\n", "~"));
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                OutputStream w = e.wrap(o);
                w.write(bytes(n));
                w.close();
                System.out.println(o.toString().equals(s));
            }
        t("sep", () -> Base64.getMimeEncoder(8, new byte[] {'A'}));
        t("small", () -> Base64.getEncoder().encode(bytes(4), new byte[7]));
        t("fits", () -> Base64.getEncoder().encode(bytes(4), new byte[9]));
        for (String s : new String[] {"", "A", "AA", "AAA", "AAAA", "AA==", "AA=",
                 "AAA=", "AAA==", "A=", "=", "====", "AAAA=", "AAAAA", "AA==A", "AA*A",
                 "AAA\n", "+/+/", "-_-_", "/w==", "+/8", "AAAA\r\nAAAA", "\n", "A\n",
                 "AA\n==", "AA=\n=", "AA==\n\n", "Zm9v YmFy", "\u00e9\u4e00"}) {
            String k = s.replace("\n", "~").replace("\r", "^");
            t("basic " + k, () -> Base64.getDecoder().decode(s));
            t("url " + k, () -> Base64.getUrlDecoder().decode(s));
            t("mime " + k, () -> Base64.getMimeDecoder().decode(s));
            t("array " + k,
                ()
                    -> Base64.getDecoder().decode(
                        s.getBytes("ISO-8859-1"), new byte[5]));
            t("stream " + k,
                ()
                    -> Base64.getMimeDecoder()
                        .wrap(new ByteArrayInputStream(s.getBytes("ISO-8859-1")))
                        .readAllBytes());
            t("plain " + k,
                ()
                    -> Base64.getDecoder()
                        .wrap(new ByteArrayInputStream(s.getBytes("ISO-8859-1")))
                        .readAllBytes());
        }
        ByteBuffer b = ByteBuffer.wrap(bytes(7));
        b.get();
        ByteBuffer r = Base64.getEncoder().encode(b);
        System.out.println(r + " " + b + " " + new String(r.array()));
        System.out.println(Base64.getDecoder().decode(r) + " " + r + " "
            + Base64.getEncoder().getClass().getName());
        byte[] all = bytes(1000);
        System.out.println(Arrays.equals(
            all, Base64.getMimeDecoder().decode(Base64.getMimeEncoder().encode(all))));
    }
}
