package it.gov.pagopa.common.utils.json;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.NumberDeserializers;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class BigDecimalScale2Deserializer extends NumberDeserializers.BigDecimalDeserializer {
    @Override
    public BigDecimal deserialize(JsonParser p, DeserializationContext ctxt) {
        return super.deserialize(p, ctxt).setScale(2, RoundingMode.HALF_DOWN);
    }
}
