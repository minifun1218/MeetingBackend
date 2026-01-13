package org.cgdi.cgdimeeting.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import org.cgdi.cgdimeeting.entity.User;

import java.io.IOException;

public class UserRoleDeserializer extends JsonDeserializer<User.UserRole> {

    @Override
    public User.UserRole deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String value = p.getText();
        if (value == null || value.isEmpty()) {
            return User.UserRole.PARTICIPANT; // Default value
        }

        try {
            // Convert to uppercase and parse
            return User.UserRole.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            // If invalid, return default
            return User.UserRole.PARTICIPANT;
        }
    }
}
