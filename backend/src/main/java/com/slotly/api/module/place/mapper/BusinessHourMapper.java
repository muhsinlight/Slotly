package com.slotly.api.module.place.mapper;

import com.slotly.api.module.place.dto.response.BusinessHourResponse;
import com.slotly.api.module.place.entity.BusinessHour;

public final class BusinessHourMapper {
    private BusinessHourMapper() {
    }

    public static BusinessHourResponse toResponse(BusinessHour hour) {
        return new BusinessHourResponse(
            hour.getId(),
            hour.getDayOfWeek(),
            hour.getOpensAt(),
            hour.getClosesAt()
        );
    }
}
