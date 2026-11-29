package com.molinex.platform.commercial.interfaces.rest.resources;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;





public record CommercialInquiryResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long id,
        @io.swagger.v3.oas.annotations.media.Schema(example="Ana Perez") String fullName,
        @io.swagger.v3.oas.annotations.media.Schema(example="ana@example.test") String email,
        @io.swagger.v3.oas.annotations.media.Schema(example="+51987654321") String phoneNumber,
        @io.swagger.v3.oas.annotations.media.Schema(example="Agro Norte") String companyName,
        @io.swagger.v3.oas.annotations.media.Schema(example="Please send information about Molinex") String message,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant submittedAt
) {
}
