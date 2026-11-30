package com.slotly.api.module.place.dto.response;

import com.slotly.api.module.place.entity.OfferingKind;
import java.math.BigDecimal;
import java.util.UUID;

public record OfferingResponse(
    UUID id,
    UUID placeId,
    String name,
    String description,
    BigDecimal price,
    Integer durationMinutes,
    OfferingKind kind,
    boolean active
) {}
