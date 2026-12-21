package com.littlevoicelabs;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;

/** The SDK's JSON setup: snake_case names, unknown fields ignored. */
final class Json {
    static final ObjectMapper MAPPER = new ObjectMapper()
            .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private Json() {}

    static JsonNode parse(String body) throws IOException {
        return MAPPER.readTree(body);
    }

    /**
     * Binds a top-level result record, then rebuilds it with its {@code raw} component set to the
     * parsed tree (whatever a body key named "raw" might have held is replaced).
     */
    static <T> T bind(JsonNode tree, Class<T> type) throws IOException {
        T value = MAPPER.treeToValue(tree, type);
        if (value == null || !type.isRecord()) {
            return value;
        }
        RecordComponent[] components = type.getRecordComponents();
        Class<?>[] types = new Class<?>[components.length];
        Object[] args = new Object[components.length];
        boolean hasRaw = false;
        try {
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                if (components[i].getName().equals("raw") && types[i] == JsonNode.class) {
                    args[i] = tree;
                    hasRaw = true;
                } else {
                    args[i] = components[i].getAccessor().invoke(value);
                }
            }
            if (!hasRaw) {
                return value;
            }
            Constructor<T> canonical = type.getDeclaredConstructor(types);
            return canonical.newInstance(args);
        } catch (ReflectiveOperationException e) {
            Throwable cause = e instanceof InvocationTargetException ? e.getCause() : e;
            throw new IOException("Could not attach the raw body to " + type.getSimpleName(), cause);
        }
    }
}
