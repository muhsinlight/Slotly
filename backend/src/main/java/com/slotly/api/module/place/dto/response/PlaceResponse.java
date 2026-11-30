package com.slotly.api.module.place.dto.response;

import java.util.UUID;

public record PlaceResponse(
    UUID id,
    UUID ownerId,
    String name,
    String description,
    String address,
    int capacity,
    boolean active,
    String timeZone
) {}
