package com.github.kjetilv.uplift.kernel.io;

import static java.util.Objects.requireNonNull;

import module java.base;

import com.github.kjetilv.uplift.hash.HashIo;

@SuppressWarnings("unused")
public final class BytesIO {
    public static String readString(DataInput input) {
        var userIdLength = HashIo.readInt(input);
        var bytes = new byte[userIdLength];
        try {
            input.readFully(bytes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read string", e);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static Instant readInstant(DataInput input) {
        try {
            return Instant.ofEpochSecond(requireNonNull(input, "input").readLong());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read instant from " + input, e);
        }
    }

    public static int writeInstant(DataOutput output, Instant instant) {
        return HashIo.writeLong(output, instant.getEpochSecond());
    }

    public static int writeEpoch(DataOutput output, Instant instant) {
        return HashIo.writeLong(output, requireNonNull(instant, "instant").getEpochSecond());
    }

    public static int writeString(DataOutput output, String value) {
        try {
            var bytes = requireNonNull(value, "value").getBytes(StandardCharsets.UTF_8);
            output.writeInt(bytes.length);
            output.write(bytes);
            return 4 + bytes.length;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to write " + value, e);
        }
    }

    public static int writeWritables(DataOutput output, Collection<? extends BinaryWritable> list) {
        if (list == null) {
            throw new IllegalArgumentException("Null list");
        }
        var len = HashIo.writeInt(output, list.size());
        var data = list.stream().mapToInt(idOut -> idOut.writeTo(output)).sum();
        return len + data;
    }

    public static byte[] nonNull(byte[] body) {
        return body == null || body.length == 0 ? NOBODY : body;
    }

    private BytesIO() {}

    private static final byte[] NOBODY = {};

    private static byte[] readTo(InputStream stream, byte[] buf, ByteArrayOutputStream baos) {
        var bytesRead = 0;
        try {
            while (true) {
                var read = stream.read(buf);
                if (read < 0) {
                    bytesRead += read;
                    baos.flush();
                    return baos.toByteArray();
                }
                baos.write(buf, 0, read);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Read failed after " + bytesRead + " bytes", e);
        }
    }
}
