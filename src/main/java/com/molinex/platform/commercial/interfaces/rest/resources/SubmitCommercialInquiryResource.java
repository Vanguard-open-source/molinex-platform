package com.molinex.platform.commercial.interfaces.rest.resources;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SubmitCommercialInquiryResource(
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="Ana Perez") String fullName,
        @NotBlank(message = "{validation.not-blank}")
        @Email(message = "{validation.email}")
        @io.swagger.v3.oas.annotations.media.Schema(example="ana@example.test") String email,
        @io.swagger.v3.oas.annotations.media.Schema(example="+51987654321") String phoneNumber,
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="Agro Norte") String companyName,
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="Please send information about Molinex") String message
) {
}
