package com.smartpark.parking.dto;

import jakarta.validation.constraints.NotBlank;

public record CheckInRequest(@NotBlank String licensePlate, @NotBlank String lotId) {}
