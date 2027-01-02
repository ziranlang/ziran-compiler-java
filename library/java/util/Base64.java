package java.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

/** Three bytes as four letters. */
public class Base64 {
    private static final String BASIC =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    private static final String URL =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

    private Base64() {
    }

    public static Encoder getEncoder() {
        return Encoder.RFC4648;
    }

    public static Encoder getUrlEncoder() {
        return Encoder.RFC4648_URLSAFE;
    }

    public static Encoder getMimeEncoder() {
        return Encoder.RFC2045;
    }

    public static Encoder getMimeEncoder(int lineLength, byte[] lineSeparator) {
        for (byte b : lineSeparator) {
            if (BASIC.indexOf(b & 255) >= 0) {
                throw new IllegalArgumentException(
                    "Illegal base64 line separator character 0x"
                    + Integer.toString(b & 255, 16));
            }
        }
        int length = lineLength & ~3;
        return length <= 0 ? Encoder.RFC4648
                           : new Encoder(BASIC, length, lineSeparator, true);
    }

    public static Decoder getDecoder() {
        return Decoder.RFC4648;
    }

    public static Decoder getUrlDecoder() {
        return Decoder.RFC4648_URLSAFE;
    }

    public static Decoder getMimeDecoder() {
        return Decoder.RFC2045;
    }

    public static class Encoder {
        static final Encoder RFC4648 = new Encoder(BASIC, -1, null, true);
        static final Encoder RFC4648_URLSAFE = new Encoder(URL, -1, null, true);
        static final Encoder RFC2045 =
            new Encoder(BASIC, 76, new byte[] {13, 10}, true);

        private final String letters;
        private final int line;
        private final byte[] separator;
        private final boolean padding;

        private Encoder(String letters, int line, byte[] separator, boolean padding) {
            this.letters = letters;
            this.line = line;
            this.separator = separator;
            this.padding = padding;
        }

        public Encoder withoutPadding() {
            return padding ? new Encoder(letters, line, separator, false) : this;
        }

        private int length(int count) {
            int length = padding ? Math.multiplyExact(4, Math.addExact(count, 2) / 3)
                                 : count / 3 * 4 + (count % 3 == 0 ? 0 : count % 3 + 1);
            return line > 0 && length > 0
                ? length + (length - 1) / line * separator.length
                : length;
        }

        public byte[] encode(byte[] source) {
            byte[] out = new byte[length(source.length)];
            write(source, out);
            return out;
        }

        public int encode(byte[] source, byte[] target) {
            int length = length(source.length);
            if (target.length < length) {
                throw new IllegalArgumentException(
                    "Output byte array is too small for encoding all input bytes");
            }
            write(source, target);
            return length;
        }

        public String encodeToString(byte[] source) {
            byte[] out = encode(source);
            return new String(out, 0, 0, out.length);
        }

        public ByteBuffer encode(ByteBuffer buffer) {
            byte[] source = new byte[buffer.remaining()];
            buffer.get(source);
            return ByteBuffer.wrap(encode(source));
        }

        public OutputStream wrap(OutputStream out) {
            Objects.requireNonNull(out);
            return new Letters(out, this);
        }

        private void write(byte[] source, byte[] out) {
            int at = 0, column = 0, whole = source.length / 3 * 3;
            for (int i = 0; i < source.length; i += 3) {
                if (column == line) {
                    for (byte b : separator)
                        out[at++] = b;
                    column = 0;
                }
                int left = source.length - i;
                int bits = (source[i] & 255) << 16
                    | (left > 1 ? (source[i + 1] & 255) << 8 : 0)
                    | (left > 2 ? source[i + 2] & 255 : 0);
                out[at++] = (byte) letters.charAt(bits >> 18);
                out[at++] = (byte) letters.charAt(bits >> 12 & 63);
                if (i < whole) {
                    out[at++] = (byte) letters.charAt(bits >> 6 & 63);
                    out[at++] = (byte) letters.charAt(bits & 63);
                } else {
                    if (left == 2)
                        out[at++] = (byte) letters.charAt(bits >> 6 & 63);
                    else if (padding)
                        out[at++] = '=';
                    if (padding)
                        out[at++] = '=';
                }
                column += 4;
            }
        }
    }

    public static class Decoder {
        static final Decoder RFC4648 = new Decoder(BASIC, false);
        static final Decoder RFC4648_URLSAFE = new Decoder(URL, false);
        static final Decoder RFC2045 = new Decoder(BASIC, true);

        private final int[] values = new int[256];
        private final boolean mime;

        private Decoder(String letters, boolean mime) {
            this.mime = mime;
            Arrays.fill(values, -1);
            for (int i = 0; i < 64; i++)
                values[letters.charAt(i)] = i;
            values['='] = -2;
        }

        public byte[] decode(byte[] source) {
            byte[] out = new byte[length(source)];
            int size = read(source, out);
            return size == out.length ? out : Arrays.copyOf(out, size);
        }

        public byte[] decode(String source) {
            byte[] bytes = new byte[source.length()];
            for (int i = 0; i < bytes.length; i++) {
                char c = source.charAt(i);
                bytes[i] = (byte) (c > 255 ? '?' : c);
            }
            return decode(bytes);
        }

        public int decode(byte[] source, byte[] target) {
            if (target.length < length(source)) {
                throw new IllegalArgumentException(
                    "Output byte array is too small for decoding all input bytes");
            }
            return read(source, target);
        }

        public ByteBuffer decode(ByteBuffer buffer) {
            int start = buffer.position();
            try {
                byte[] source = new byte[buffer.remaining()];
                buffer.get(source);
                return ByteBuffer.wrap(decode(source));
            } catch (IllegalArgumentException e) {
                buffer.position(start);
                throw e;
            }
        }

        public InputStream wrap(InputStream in) {
            Objects.requireNonNull(in);
            return new Bytes(in, values, mime);
        }

        private int length(byte[] source) {
            int count = source.length, letters = count;
            if (count == 0)
                return 0;
            if (count < 2) {
                if (mime)
                    return 0;
                throw new IllegalArgumentException(
                    "Input byte[] should at least have 2 bytes for base64 bytes");
            }
            int padding = 0;
            if (mime) {
                for (int i = 0; i < count; i++) {
                    int b = source[i] & 255;
                    if (b == '=') {
                        letters -= count - i;
                        break;
                    }
                    if (values[b] == -1)
                        letters--;
                }
                count = letters;
                padding = (4 - (letters & 3)) & 3;
                return 3 * ((count + 3) / 4) - padding;
            }
            if (source[count - 1] == '=')
                padding = source[count - 2] == '=' ? 2 : 1;
            if (padding == 0 && (count & 3) != 0)
                padding = 4 - (count & 3);
            return 3 * ((count + 3) / 4) - padding;
        }

        private int read(byte[] source, byte[] out) {
            int at = 0, bits = 0, shift = 18, i = 0;
            while (i < source.length) {
                int b = source[i++] & 255, value = values[b];
                if (value < 0) {
                    if (value == -2) {
                        if (shift == 6 && (i == source.length || source[i++] != '=')
                            || shift == 18) {
                            throw new IllegalArgumentException(
                                "Input byte array has wrong 4-byte ending unit");
                        }
                        break;
                    }
                    if (mime)
                        continue;
                    throw new IllegalArgumentException(
                        "Illegal base64 character " + Integer.toString((byte) b, 16));
                }
                bits |= value << shift;
                shift -= 6;
                if (shift < 0) {
                    out[at++] = (byte) (bits >> 16);
                    out[at++] = (byte) (bits >> 8);
                    out[at++] = (byte) bits;
                    shift = 18;
                    bits = 0;
                }
            }
            if (shift == 6) {
                out[at++] = (byte) (bits >> 16);
            } else if (shift == 0) {
                out[at++] = (byte) (bits >> 16);
                out[at++] = (byte) (bits >> 8);
            } else if (shift == 12) {
                throw new IllegalArgumentException(
                    "Last unit does not have enough valid bits");
            }
            while (i < source.length) {
                if (mime && values[source[i++] & 255] < 0)
                    continue;
                throw new IllegalArgumentException(
                    "Input byte array has incorrect ending byte at " + i);
            }
            return at;
        }
    }

    /** Writes the letters for the bytes that it gets. */
    private static class Letters extends OutputStream {
        private final OutputStream out;
        private final Encoder encoder;
        private final byte[] kept = new byte[3];
        private int count, column;
        private boolean closed;

        Letters(OutputStream out, Encoder encoder) {
            this.out = out;
            this.encoder = encoder;
        }

        public void write(int b) throws IOException {
            if (closed)
                throw new IOException("Stream is closed");
            kept[count++] = (byte) b;
            if (count == 3)
                put();
        }

        public void write(byte[] b, int off, int len) throws IOException {
            if (closed)
                throw new IOException("Stream is closed");
            Objects.checkFromIndexSize(off, len, b.length);
            for (int i = 0; i < len; i++)
                write(b[off + i]);
        }

        private void put() throws IOException {
            if (column == encoder.line) {
                out.write(encoder.separator);
                column = 0;
            }
            byte[] unit = new byte[count];
            for (int i = 0; i < count; i++)
                unit[i] = kept[i];
            out.write(encoder.encode(unit));
            column += 4;
            count = 0;
        }

        public void flush() throws IOException {
            out.flush();
        }

        public void close() throws IOException {
            if (closed)
                return;
            closed = true;
            if (count > 0)
                put();
            out.close();
        }
    }

    /** Reads the bytes of the letters of another stream. */
    private static class Bytes extends InputStream {
        private final InputStream in;
        private final int[] values;
        private final boolean mime;
        private final int[] ready = new int[3];
        private int next, count;
        private boolean end, closed;

        Bytes(InputStream in, int[] values, boolean mime) {
            this.in = in;
            this.values = values;
            this.mime = mime;
        }

        public int read() throws IOException {
            if (closed)
                throw new IOException("Stream is closed");
            if (next == count && !fill())
                return -1;
            return ready[next++];
        }

        public int read(byte[] b, int off, int len) throws IOException {
            if (closed)
                throw new IOException("Stream is closed");
            Objects.checkFromIndexSize(off, len, b.length);
            int done = 0;
            while (done < len) {
                int value = read();
                if (value < 0)
                    return done == 0 ? -1 : done;
                b[off + done++] = (byte) value;
            }
            return done;
        }

        private boolean fill() throws IOException {
            int bits = 0, letters = 0;
            while (!end && letters < 4) {
                int b = in.read();
                if (b < 0) {
                    end = true;
                    if (letters == 1)
                        throw new IOException(
                            "Base64 stream has one un-decoded dangling byte.");
                    break;
                }
                int value = values[b & 255];
                if (value == -2) {
                    end = true;
                    if (letters < 2 || letters == 2 && in.read() != '=') {
                        throw new IOException(
                            "Illegal base64 ending sequence:" + (24 - 6 * letters));
                    }
                    break;
                }
                if (value < 0) {
                    if (mime)
                        continue;
                    throw new IOException(
                        "Illegal base64 character 0x" + Integer.toString(b, 16));
                }
                bits = bits << 6 | value;
                letters++;
            }
            bits <<= 6 * (4 - letters);
            next = 0;
            count = letters == 0 ? 0 : letters - 1;
            for (int i = 0; i < count; i++)
                ready[i] = bits >> 16 - 8 * i & 255;
            return count > 0;
        }

        public int available() throws IOException {
            if (closed)
                throw new IOException("Stream is closed");
            return in.available();
        }

        public void close() throws IOException {
            if (closed)
                return;
            closed = true;
            in.close();
        }
    }
}
