package com.slotly.api.module.waitlist.mapper;

import com.slotly.api.module.waitlist.dto.response.WaitlistResponse;
import com.slotly.api.module.waitlist.entity.WaitlistEntry;
import com.slotly.api.module.waitlist.entity.WaitlistStatus;
import java.time.Instant;
import java.time.ZoneId;

public final class WaitlistMapper {
    private WaitlistMapper() {
    }

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Europe/Istanbul");

    public static WaitlistResponse toResponse(WaitlistEntry entry) {
        return toResponse(entry, entry.getStatus(), DEFAULT_ZONE);
    }

    public static WaitlistResponse toResponse(WaitlistEntry entry, ZoneId timeZone) {
        return toResponse(entry, entry.getStatus(), timeZone);
    }

    public static WaitlistResponse at(WaitlistEntry entry, Instant now) {
        return at(entry, now, DEFAULT_ZONE);
    }

    public static WaitlistResponse at(WaitlistEntry entry, Instant now, ZoneId timeZone) {
        return toResponse(entry, entry.isDue(now) ? WaitlistStatus.EXPIRED : entry.getStatus(), timeZone);
    }

    private static WaitlistResponse toResponse(WaitlistEntry entry, WaitlistStatus status, ZoneId timeZone) {
        return new WaitlistResponse(
            entry.getId(),
            entry.getPlace().getId(),
            entry.getPlace().getName(),
            entry.getOffering().getId(),
            entry.getOffering().getName(),
            entry.getRequestedStartsAt(),
            entry.getRequestedEndsAt(),
            status.name(),
            entry.getOfferExpiresAt(),
            timeZone.getId()
        );
    }
}
