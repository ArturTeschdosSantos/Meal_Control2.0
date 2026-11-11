package com.example.educontrol.clinic;

import java.time.LocalDate;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class PatientDateConverter implements AttributeConverter<LocalDate, String> {
    private final PatientDataConverter delegate = new PatientDataConverter();

    @Override
    public String convertToDatabaseColumn(LocalDate value) {
        return value == null ? null : delegate.convertToDatabaseColumn(value.toString());
    }

    @Override
    public LocalDate convertToEntityAttribute(String value) {
        return value == null ? null : LocalDate.parse(delegate.convertToEntityAttribute(value));
    }
}
