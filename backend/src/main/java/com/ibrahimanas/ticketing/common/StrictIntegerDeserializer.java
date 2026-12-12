package com.ibrahimanas.ticketing.common;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import java.io.IOException;

/**
 * Accepts only a JSON integer token. Rejects 1.5, "2", true and other types instead of
 * letting Jackson silently coerce or truncate them, as the booking rules require.
 * A JSON null is returned as null so Bean Validation can report it as a missing value.
 */
public class StrictIntegerDeserializer extends StdDeserializer<Integer> {
    public StrictIntegerDeserializer() { super(Integer.class); }

    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (parser.currentToken() == JsonToken.VALUE_NUMBER_INT) {
            return parser.getIntValue();
        }
        if (parser.currentToken() == JsonToken.VALUE_NULL) {
            return null;
        }
        return (Integer) context.handleUnexpectedToken(Integer.class, parser);
    }

    @Override
    public Integer getNullValue(DeserializationContext context) {
        return null;
    }
}
