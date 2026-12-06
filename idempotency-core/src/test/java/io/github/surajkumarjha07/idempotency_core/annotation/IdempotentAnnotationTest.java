package io.github.surajkumarjha07.idempotency_core.annotation;

import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class IdempotentAnnotationTest {

    static class Sample {
        @Idempotent
        public void withDefaults() {}

        @Idempotent(key = "#p0", header = "x-idempotency-key", ttl = 5, cacheResponse = false)
        public void withOverrides(String a) {}
    }

    private static Idempotent on(String methodName) {
        for (Method m : Sample.class.getDeclaredMethods()) {
            if (m.getName().equals(methodName)) return m.getAnnotation(Idempotent.class);
        }
        throw new IllegalArgumentException(methodName);
    }

    @Test
    public void isRetainedAtRuntime() {
        Retention retention = Idempotent.class.getAnnotation(Retention.class);

        assertNotNull(retention);
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
    }

    @Test
    public void targetMethodsOnly() {
        Target target = Idempotent.class.getAnnotation(Target.class);

        assertNotNull(target);
        assertTrue(Arrays.asList(target.value()).contains(ElementType.METHOD));
    }

    @Test
    public void hasExpectedDefaults() {
        Idempotent ann = on("withDefaults");

        assertNotNull(ann, "annotation must be readable via reflection");
        assertEquals("", ann.key());
        assertEquals("Idempotency-Key", ann.header());
        assertTrue(ann.cacheResponse());
        assertTrue(ann.ttl() > 0);
        assertNotNull(ann.timeUnit());
    }

    @Test
    void overridesAreReadBack() {
        Idempotent ann = on("withOverrides");

        assertEquals("#p0", ann.key());
        assertEquals("x-idempotency-key", ann.header());
        assertEquals(5, ann.ttl());
        assertFalse(ann.cacheResponse());
    }
}
