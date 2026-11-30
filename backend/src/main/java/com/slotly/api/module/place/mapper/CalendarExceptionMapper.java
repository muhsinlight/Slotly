package com.slotly.api.module.place.mapper;

import com.slotly.api.module.place.dto.response.CalendarExceptionResponse;
import com.slotly.api.module.place.entity.CalendarException;

public final class CalendarExceptionMapper {
    private CalendarExceptionMapper() {
    }

    public static CalendarExceptionResponse toResponse(CalendarException exception) {
        return new CalendarExceptionResponse(
            exception.getId(),
            exception.getDate(),
            exception.isClosed(),
            exception.getOpensAt(),
            exception.getClosesAt()
        );
    }
}
