package io.github.surajkumarjha07.idempotency.autoconfigure.autoconfigure.serialization;

import io.github.surajkumarjha07.idempotency_core.exception.IdempotencySerializationException;
import io.github.surajkumarjha07.idempotency_core.serialization.ResponseSerializer;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Type;

public class JacksonResponseSerializer implements ResponseSerializer {

    private static final byte[] EMPTY = new byte[0];
    private final ObjectMapper objectMapper;

    public JacksonResponseSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public byte[] serialize(Object response) {
        if (response == null) {
            return EMPTY;
        }
        try {
            return objectMapper.writeValueAsBytes(response);
        } catch (JacksonException e) {
            throw new IdempotencySerializationException("Could not serialize response", e);
        }
    }

    @Override
    public Object deserialize(byte[] data, Type returnType) {
        if (data == null || data.length == 0) {
            return null;
        }
        try {
            JavaType javaType = objectMapper.constructType(returnType);
            return objectMapper.readValue(data, javaType);
        } catch (JacksonException e) {
            throw new IdempotencySerializationException("Could not deserialize cached response", e);
        }
    }
}