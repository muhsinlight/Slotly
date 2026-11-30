package com.slotly.api.module.waitlist.dto.response;

import java.time.Instant;
import java.util.UUID;

public record WaitlistResponse(
    UUID id,
    UUID placeId,
    String placeName,
    UUID offeringId,
    String offeringName,
    Instant startsAt,
    Instant endsAt,
    String status,
    Instant offerExpiresAt,
    String timeZone
) {}
