package com.littlevoicelabs;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import java.io.IOException;

/** Reads a {@link Usage} from the API's snake_case {@code usage} block. */
final class UsageDeserializer extends StdDeserializer<Usage> {
    UsageDeserializer() {
        super(Usage.class);
    }

    @Override
    public Usage deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode n = p.readValueAsTree();
        return new Usage(
                text(n, "tier"),
                text(n, "price_plan"),
                n.path("rate_usd_per_minute").asDouble(),
                n.path("this_call_seconds").asInt(),
                n.path("this_call_cost_usd").asDouble(),
                n.path("requests_per_minute_limit").asInt(),
                n.hasNonNull("requests_remaining_this_minute") ? n.get("requests_remaining_this_minute").asInt() : null,
                n.path("minutes_used").asDouble(),
                text(n, "minutes_used_period"),
                n.path("minutes_remaining").asDouble(),
                text(n, "next_expiry"));
    }

    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }
}
