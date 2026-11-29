package com.molinex.platform.commercial.domain.model.valueobjects;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

public record ContactInformation(
        String fullName,
        EmailAddress email,
        PhoneNumber phoneNumber,
        String companyName
) {
    public ContactInformation {
        if (fullName == null || fullName.isBlank() || fullName.length() > 150)
            throw new IllegalArgumentException("validation.contact-information.full-name.invalid");
        if (companyName == null || companyName.isBlank() || companyName.length() > 150)
            throw new IllegalArgumentException("validation.contact-information.company-name.invalid");
        if (email == null) throw new IllegalArgumentException("validation.email-address.required");
    }
}
