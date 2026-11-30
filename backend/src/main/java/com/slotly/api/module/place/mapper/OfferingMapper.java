package com.slotly.api.module.place.mapper;

import com.slotly.api.module.place.dto.response.OfferingResponse;
import com.slotly.api.module.place.entity.Offering;

public final class OfferingMapper {
    private OfferingMapper() {
    }

    public static OfferingResponse toResponse(Offering offering) {
        return new OfferingResponse(
            offering.getId(),
            offering.getPlace().getId(),
            offering.getName(),
            offering.getDescription(),
            offering.getPrice(),
            offering.getDurationMinutes(),
            offering.getKind(),
            offering.isActive()
        );
    }
}
