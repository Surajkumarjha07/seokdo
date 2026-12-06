package io.github.surajkumarjha07.idempotency_core.serialization;

import java.lang.reflect.Type;

public interface ResponseSerializer {
    byte[] serialize(Object response);
    Object deserialize(byte[] data, Type returnType);
}
