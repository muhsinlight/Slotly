package com.slotly.api.module.place.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record CalendarExceptionResponse(UUID id, LocalDate date, boolean closed, LocalTime opensAt, LocalTime closesAt) {}
