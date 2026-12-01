package ca.mcgill.ecse321.hardwarestoremanagement.config;

import java.sql.Date;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * Sends and reads java.sql.Date as a plain "yyyy-MM-dd" day. By default Jackson treats it as a UTC timestamp, so
 * "2026-11-28" became midnight UTC, which is still the 27th in Montreal, and was stored a day early.
 */
@Configuration
public class JsonDateConfiguration {

  @Bean
  public JacksonModule sqlDateModule() {
    SimpleModule module = new SimpleModule("SqlDateAsDay");
    module.addSerializer(Date.class, new ValueSerializer<Date>() {
      @Override
      public void serialize(Date value, JsonGenerator generator, SerializationContext context) {
        generator.writeString(value.toString());
      }
    });
    module.addDeserializer(Date.class, new ValueDeserializer<Date>() {
      @Override
      public Date deserialize(JsonParser parser, DeserializationContext context) {
        if (parser.currentToken() == JsonToken.VALUE_NUMBER_INT) {
          return new Date(parser.getLongValue());
        }
        String text = parser.getString().trim();
        if (text.isEmpty()) {
          return null;
        }
        // Takes the day from "yyyy-MM-dd" or an older "yyyy-MM-ddT..." timestamp.
        try {
          return Date.valueOf(text.length() > 10 ? text.substring(0, 10) : text);
        } catch (IllegalArgumentException e) {
          return (Date) context.handleWeirdStringValue(Date.class, text, "expected a date as yyyy-MM-dd");
        }
      }
    });
    return module;
  }
}
