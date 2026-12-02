package com.smartpark.lot.dto;

public record AvailabilityResponse(String lotId, int capacity, int occupiedSpaces, int availableSpaces) {}
