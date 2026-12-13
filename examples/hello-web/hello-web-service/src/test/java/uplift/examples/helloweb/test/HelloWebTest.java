package uplift.examples.helloweb.test;

import static org.assertj.core.api.Assertions.assertThat;

import module java.base;
import module java.net.http;

import com.github.kjetilv.uplift.flambda.LambdaTestCase;
import com.github.kjetilv.uplift.lambda.LambdaHandler;
import org.junit.jupiter.api.Test;
import uplift.examples.helloweb.HelloWeb;

class HelloWebTest extends LambdaTestCase {

    @Test
    void helloYou() {
        assertResponse("you", """
                Hello, %s!
                """.formatted("/you"));
    }

    @Test
    void helloStranger() {
        var random = UUID.randomUUID().toString();
        assertResponse(random, """
                Hello, %s!
                """.formatted("/" + random));
    }

    @Override
    protected LambdaHandler lambdaHandler() {
        return new HelloWeb();
    }

    private void assertResponse(String someRando, String greeting) {
        reqs().get("/" + someRando)
                .thenApply(HttpResponse::body)
                .thenAccept(body -> assertThat(body).isEqualTo(greeting))
                .join();
    }
}
