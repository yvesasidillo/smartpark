package com.smartpark.parking.dto;

import jakarta.validation.constraints.NotBlank;

public record CheckOutRequest(@NotBlank String licensePlate) {}
