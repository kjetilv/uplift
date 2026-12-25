package com.github.kjetilv.uplift.lambda;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.US_ASCII;

import module java.base;

final class Base64Utils {
    static String stringFromBase64(String base64) {
        return new String(fromBase64(base64), ISO_8859_1);
    }

    static byte[] fromBase64(String base64) {
        try {
            return Base64.getDecoder().decode(base64);
        } catch (Exception e) {
            throw new IllegalStateException("Could not decode `" + base64 + "`", e);
        }
    }

    static String toBase64(byte[] body) {
        try {
            return new String(Base64.getEncoder().encode(body), ISO_8859_1);
        } catch (Exception e) {
            throw new IllegalStateException("Could not encode " + body.length + " bytes", e);
        }
    }

    static String toBase64(InputStream body) {
        var byteArrayOutputStream = new ByteArrayOutputStream();
        var base64Encoder = Base64.getEncoder().wrap(byteArrayOutputStream);
        try {
            body.transferTo(base64Encoder);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to transfer body to base64", e);
        }
        return byteArrayOutputStream.toString(US_ASCII);
    }

    private Base64Utils() {}
}
