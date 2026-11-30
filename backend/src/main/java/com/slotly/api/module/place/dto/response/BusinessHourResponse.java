package com.slotly.api.module.place.dto.response;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

public record BusinessHourResponse(
    UUID id,
    DayOfWeek dayOfWeek,
    LocalTime opensAt,
    LocalTime closesAt
) {}
