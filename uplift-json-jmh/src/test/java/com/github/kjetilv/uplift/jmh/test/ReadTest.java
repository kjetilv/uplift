package com.github.kjetilv.uplift.jmh.test;

import static org.assertj.core.api.Assertions.assertThat;
import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;

import module java.base;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.github.kjetilv.uplift.hash.HashKind;
import com.github.kjetilv.uplift.jmh.Tweet;
import com.github.kjetilv.uplift.jmh.TweetRW;
import com.github.kjetilv.uplift.json.mame.MemoizingJsonSessions;
import com.github.kjetilv.uplift.json.records.RecordReader;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.openjdk.jmh.annotations.Benchmark;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Disabled
public class ReadTest {
    public static final ObjectMapper objectMapper = JsonMapper.builder()
            .disable(FAIL_ON_UNKNOWN_PROPERTIES)
            .changeDefaultPropertyInclusion(value -> value.withValueInclusion(JsonInclude.Include.NON_DEFAULT)
                    .withContentInclusion(JsonInclude.Include.NON_DEFAULT))
            .build();

    //    @Fork(value = 2, warmups = 2)
    //    @Threads(8)
    @Benchmark
    public Tweet readTweetUplift() {
        var reader1 = TweetRW.INSTANCE.jsonBytesReader();
        return reader1.read(data);
    }

    @Test
    void read() {
        var read1 = bReader.read(data);
        var read1a = bReader.read(data);
        assertThat(read1).isNotNull();

        var read3 = objectMapper.readValue(data, Tweet.class);
        assertThat(read3).isNotNull();

        //        assertThat(read2).isEqualTo(read3);
        //        assertThat(read1).isEqualTo(read3);

        //
    }

    private static final URL RESOURCE = Objects.requireNonNull(
            Thread.currentThread().getContextClassLoader().getResource("48.json"), "resource");
    private static final byte[] data;
    private static final RecordReader<byte[], Tweet> bReader;

    static {
        try (var out = new ByteArrayOutputStream()) {
            try (var inputStream = RESOURCE.openStream()) {
                inputStream.transferTo(out);
            }
            data = out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        bReader = TweetRW.INSTANCE.jsonBytesReader(MemoizingJsonSessions.create(HashKind.K128));
    }
}
