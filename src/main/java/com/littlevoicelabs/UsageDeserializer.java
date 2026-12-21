package com.littlevoicelabs;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import java.io.IOException;

/** Reads a {@link Usage}, where {@code minutes_remaining} is a number or the string "unlimited". */
final class UsageDeserializer extends StdDeserializer<Usage> {
    UsageDeserializer() {
        super(Usage.class);
    }

    @Override
    public Usage deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonNode n = p.readValueAsTree();
        JsonNode left = n.get("minutes_remaining");
        boolean unlimited = left != null && left.isTextual() && "unlimited".equalsIgnoreCase(left.asText());
        Double remaining = null;
        if (left != null && left.isNumber()) {
            remaining = left.asDouble();
        } else if (left != null && left.isTextual() && !unlimited) {
            try {
                remaining = Double.valueOf(left.asText());
            } catch (NumberFormatException ignored) {
                // unknown string value: leave null
            }
        }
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
                remaining,
                unlimited,
                text(n, "next_expiry"),
                n.hasNonNull("cycle_cost_usd") ? n.get("cycle_cost_usd").asDouble() : null,
                text(n, "cycle_ends"));
    }

    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }
}
