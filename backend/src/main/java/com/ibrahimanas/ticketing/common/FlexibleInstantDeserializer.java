package com.ibrahimanas.ticketing.common;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Parses an instant from ISO-8601 with offset/Z, or a zone-less local date-time
 * (as sent by HTML datetime-local inputs), which is interpreted as UTC.
 */
public class FlexibleInstantDeserializer extends StdDeserializer<Instant> {
    public FlexibleInstantDeserializer() { super(Instant.class); }

    @Override
    public Instant deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String text = parser.getValueAsString();
        if (text == null || text.isBlank()) {
            return null;
        }
        return parse(text.trim());
    }

    /** Shared parsing for JSON bodies and query parameters. */
    public static Instant parse(String text) {
        try {
            return Instant.parse(text);
        } catch (RuntimeException ignored) {
            // fall through to offset / local forms
        }
        try {
            return OffsetDateTime.parse(text).toInstant();
        } catch (RuntimeException ignored) {
            // fall through to local form
        }
        return LocalDateTime.parse(text).toInstant(ZoneOffset.UTC);
    }
}
