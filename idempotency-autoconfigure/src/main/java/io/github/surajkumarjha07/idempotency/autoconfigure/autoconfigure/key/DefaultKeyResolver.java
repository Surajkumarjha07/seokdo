package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.key;

import io.github.surajkumarjha07.idempotency_core.annotation.Idempotent;
import io.github.surajkumarjha07.idempotency_core.exception.MissingIdempotencyKeyException;
import io.github.surajkumarjha07.idempotency_core.contexts.IdempotencyContext;
import io.github.surajkumarjha07.idempotency_core.key.KeyResolver;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DefaultKeyResolver implements KeyResolver {
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer nameDiscoverer = new DefaultParameterNameDiscoverer();
    private final Map<String, Expression> cache = new ConcurrentHashMap<>();

    @Override
    public String resolve(IdempotencyContext ctx) {
        Idempotent ann = ctx.annotation();
        String rawKey = StringUtils.hasText(ann.key())
                ? evaluateSpel(ann.key(), ctx)
                : fromHeader(ann.header(), ctx);

        Method m = ctx.method();
        return m.getDeclaringClass().getName() + "#" + m.getName() + "#" + ":" + rawKey;
    }

    private String fromHeader(String headerName, IdempotencyContext ctx) {
        String value = ctx.headers().get(headerName);
        if (!StringUtils.hasText(value)) {
            throw new MissingIdempotencyKeyException(
                    "Missing required header: " + headerName
            );
        }

        return value.trim();
    }

    @SuppressWarnings("SpellCheckingInspection")
    private String evaluateSpel(String expression, IdempotencyContext ctx) {
        Expression exp = cache.computeIfAbsent(expression, parser::parseExpression);
        var evalCtx = new MethodBasedEvaluationContext(
                ctx.target(), ctx.method(), ctx.args(), nameDiscoverer
        );
        Object value = exp.getValue(evalCtx);
        if(value == null || !StringUtils.hasText(value.toString())) {
            throw new MissingIdempotencyKeyException(
                    "Idempotency key expression '" + expression + "' evaluated to empty"
            );
        }

        return value.toString();
    }
}
