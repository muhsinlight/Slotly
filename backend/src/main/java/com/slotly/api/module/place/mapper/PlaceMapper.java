package com.slotly.api.module.place.mapper;

import com.slotly.api.module.place.dto.response.PlaceResponse;
import com.slotly.api.module.place.entity.Place;
import java.time.ZoneId;

public final class PlaceMapper {
    private PlaceMapper() {
    }

    public static PlaceResponse toResponse(Place place, ZoneId zone) {
        return new PlaceResponse(
            place.getId(),
            place.getOwner().getId(),
            place.getName(),
            place.getDescription(),
            place.getAddress(),
            place.getCapacity(),
            place.isActive(),
            zone.getId()
        );
    }
}
