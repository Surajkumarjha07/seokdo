package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.aspect;

import io.github.surajkumarjha07.idempotency_core.annotation.Idempotent;
import io.github.surajkumarjha07.idempotency_core.exception.PayloadMismatchException;
import io.github.surajkumarjha07.idempotency_core.exception.RequestInProgressException;
import io.github.surajkumarjha07.idempotency_core.contexts.IdempotencyContext;
import io.github.surajkumarjha07.idempotency_core.key.KeyResolver;
import io.github.surajkumarjha07.idempotency_core.model.IdempotencyRecord;
import io.github.surajkumarjha07.idempotency_core.enums.IdempotencyStatus;
import io.github.surajkumarjha07.idempotency_core.serialization.ResponseSerializer;
import io.github.surajkumarjha07.idempotency_core.store.IdempotencyStore;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Collections;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

@Aspect
public class IdempotencyAspect {
    private final IdempotencyStore store;
    private final KeyResolver resolver;
    private final ResponseSerializer serializer;
    private final Duration lockTtl;

    public IdempotencyAspect(IdempotencyStore store, KeyResolver resolver,
                             ResponseSerializer serializer, Duration lockTtl) {
        this.store = store;
        this.resolver = resolver;
        this.serializer = serializer;
        this.lockTtl = lockTtl;
    }

    @Around("@annotation(idempotent)")
    public Object around(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();

        var ctx = new IdempotencyContext(
                method, joinPoint.getArgs(), joinPoint.getTarget(), idempotent, currentHeaders()
        );
        String key = resolver.resolve(ctx);
        String requestHash = hash(serializer.serialize(joinPoint.getArgs()));

        if(!store.tryAcquire(key, requestHash, lockTtl)) {
            return relayOrReject(key, requestHash, method);
        }

        try {
            Object result = joinPoint.proceed();
            if (idempotent.cacheResponse()) {
                Duration ttl = Duration.of(idempotent.ttl(), idempotent.timeUnit().toChronoUnit());
                store.complete(key, serializer.serialize(result), ttl);
            } else {
                store.release(key);
            }

            return result;
        } catch (Throwable ex) {
               store.release(key);
               throw ex;
        }
    }

    private Object relayOrReject(String key, String requestHash, Method method) {
        IdempotencyRecord record = store.find(key)
                .orElseThrow(() -> new RequestInProgressException(key));

        if (record.status().equals(IdempotencyStatus.IN_PROGRESS.name())) {
            throw new RequestInProgressException(key);
        }
        if (!record.requestHash().equals(requestHash)) {
            throw new PayloadMismatchException(key);
        }

        return serializer.deserialize(record.response(), method.getGenericReturnType());
    }

    private Map<String, String> currentHeaders() {
        Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
            HttpServletRequest request = servletRequestAttributes.getRequest();
            Collections.list(request.getHeaderNames())
                    .forEach(name -> headers.put(name, request.getHeader(name)));
        }

        return headers;
    }

    private String hash(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalArgumentException("SHA-256 unavailable", e);
        }
    }
}
