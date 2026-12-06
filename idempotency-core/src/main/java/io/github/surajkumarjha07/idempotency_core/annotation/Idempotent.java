package io.github.surajkumarjha07.idempotency_core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {
    String key() default "";
    String header() default "Idempotency-Key";
    long ttl() default 24;
    TimeUnit timeUnit() default TimeUnit.HOURS;
    boolean cacheResponse() default true;
}
