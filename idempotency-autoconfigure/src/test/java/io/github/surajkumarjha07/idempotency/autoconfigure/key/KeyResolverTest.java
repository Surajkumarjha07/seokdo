package io.github.surajkumarjha07.idempotency.autoconfigure.key;

import io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.key.DefaultKeyResolver;
import io.github.surajkumarjha07.idempotency_core.annotation.Idempotent;
import io.github.surajkumarjha07.idempotency_core.exception.MissingIdempotencyKeyException;
import io.github.surajkumarjha07.idempotency_core.contexts.IdempotencyContext;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("SpellCheckingInspection")
public class KeyResolverTest {

    private final DefaultKeyResolver resolver = new DefaultKeyResolver();

    static class Target {

        @Idempotent(header = "Idempotency-Key")
        public void byHeader(String body) {}

        @Idempotent(header = "X-Request-Id")
        public void byCustomHeader(String body) {}

        @Idempotent(key = "#p0")
        public void bySpelFirstArg(String orderId) {}

        @Idempotent(key = "#p0.id + '-' + #p1")
        public void bySpelComposite(Order order, String userId) {}

        @Idempotent(key = "#p0")
        public void bySpelOther(String value) {}
    }

    record Order(String id) {}

    private static Method method(String name) {
        for (Method m : Target.class.getDeclaredMethods()) {
            if (m.getName().equals(name)) return m;
        }
        throw new IllegalArgumentException("No method " + name);
    }

    private static IdempotencyContext ctx(String methodName, Object[] args, Map<String, String> headers) {
        Method m = method(methodName);
        return new IdempotencyContext(m, args, new Target(), m.getAnnotation(Idempotent.class), headers);
    }

    private static Map<String, String> headers(String... kv) {
        Map<String, String> h = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (int i = 0; i < kv.length; i += 2) h.put(kv[i], kv[i + 1]);
        return h;
    }

    @Test
    void resolvesKeyFromHeader() {
        String key = resolver.resolve(ctx("byHeader", new Object[]{"body"}, headers("Idempotency-Key", "abc-123")));

        assertTrue(key.endsWith(":abc-123"), key);
        assertTrue(key.contains(Target.class.getName()), key);
        assertTrue(key.contains("byHeader"), key);
    }

    @Test
    void headerLookupIsCaseInsensitive() {
        String key = resolver.resolve(ctx("byHeader", new Object[]{"body"}, headers("idempotency-key", "abc-123")));

        assertTrue(key.endsWith(":abc-123"), key);
    }

    @Test
    void trimsWhitespaceAroundHeaderValue() {
        String key = resolver.resolve(ctx("byHeader", new Object[]{"body"}, headers("Idempotency-Key", "  abc-123  ")));

        assertTrue(key.endsWith(":abc-123"), key);
    }

    @Test
    void usesCustomHeaderNameFromAnnotation() {
        String key = resolver.resolve(ctx("byCustomHeader", new Object[]{"body"}, headers("X-Request-Id", "req-9")));

        assertTrue(key.endsWith(":req-9"), key);
    }

    @Test
    void throwsWhenHeaderMissing() {
        assertThrows(MissingIdempotencyKeyException.class,
                () -> resolver.resolve(ctx("byHeader", new Object[]{"body"}, headers())));
    }

    @Test
    void throwsWhenHeaderBlank() {
        assertThrows(MissingIdempotencyKeyException.class,
                () -> resolver.resolve(ctx("byHeader", new Object[]{"body"}, headers("Idempotency-Key", "   "))));
    }

    @Test
    void throwsWhenOnlyADifferentHeaderIsPresent() {
        assertThrows(MissingIdempotencyKeyException.class,
                () -> resolver.resolve(ctx("byCustomHeader", new Object[]{"body"}, headers("Idempotency-Key", "abc"))));
    }

    @Test
    void resolvesKeyFromSpelOnFirstArgument() {
        String key = resolver.resolve(ctx("bySpelFirstArg", new Object[]{"order-42"}, headers()));

        assertTrue(key.endsWith(":order-42"), key);
    }

    @Test
    void spelTakesPriorityOverHeader() {
        String key = resolver.resolve(ctx("bySpelFirstArg", new Object[]{"order-42"},
                headers("Idempotency-Key", "ignored")));

        assertTrue(key.endsWith(":order-42"), key);
    }

    @Test
    void resolvesCompositeSpelExpression() {
        String key = resolver.resolve(ctx("bySpelComposite",
                new Object[]{new Order("o-7"), "user-1"}, headers()));

        assertTrue(key.endsWith(":o-7-user-1"), key);
    }

    @Test
    void throwsWhenSpelEvaluatesToNull() {
        assertThrows(MissingIdempotencyKeyException.class,
                () -> resolver.resolve(ctx("bySpelFirstArg", new Object[]{null}, headers())));
    }

    @Test
    void throwsWhenSpelEvaluatesToEmptyString() {
        assertThrows(MissingIdempotencyKeyException.class,
                () -> resolver.resolve(ctx("bySpelFirstArg", new Object[]{""}, headers())));
    }

    // Namespacing
    @Test
    void sameRawKeyOnDifferentMethodsProducesDifferentKeys() {
        String k1 = resolver.resolve(ctx("bySpelFirstArg", new Object[]{"same"}, headers()));
        String k2 = resolver.resolve(ctx("bySpelOther", new Object[]{"same"}, headers()));

        assertNotEquals(k1, k2);
    }

    @Test
    void sameInputsProduceSameKey() {
        String k1 = resolver.resolve(ctx("byHeader", new Object[]{"body"}, headers("Idempotency-Key", "abc")));
        String k2 = resolver.resolve(ctx("byHeader", new Object[]{"body"}, headers("Idempotency-Key", "abc")));

        assertEquals(k1, k2);
    }
}