package com.slotly.api;

import com.slotly.api.module.booking.entity.Appointment;
import com.slotly.api.module.booking.entity.AppointmentStatus;
import com.slotly.api.module.booking.mapper.AppointmentMapper;
import com.slotly.api.module.waitlist.entity.WaitlistEntry;
import com.slotly.api.module.waitlist.entity.WaitlistStatus;
import com.slotly.api.module.waitlist.mapper.WaitlistMapper;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MapperTests {
    @Test
    void appointmentPreservesCustomerNameAndExplicitTimeZone() {
        Appointment appointment = mock(Appointment.class, RETURNS_DEEP_STUBS);
        when(appointment.getCustomer().getFirstName()).thenReturn("Ada");
        when(appointment.getCustomer().getLastName()).thenReturn("Lovelace");
        when(appointment.getStatus()).thenReturn(AppointmentStatus.values()[0]);

        var response = AppointmentMapper.toResponse(appointment, ZoneId.of("UTC"));

        assertEquals("Ada Lovelace", response.customerName());
        assertEquals("UTC", response.timeZone());
        assertEquals(appointment.getStatus().name(), response.status());
    }

    @Test
    void expiredOfferIsProjectedWithoutChangingStoredStatus() {
        WaitlistEntry entry = mock(WaitlistEntry.class, RETURNS_DEEP_STUBS);
        Instant now = Instant.parse("2026-11-30T08:00:00Z");
        when(entry.getStatus()).thenReturn(WaitlistStatus.OFFERED);
        when(entry.isDue(now)).thenReturn(true);

        var response = WaitlistMapper.at(entry, now, ZoneId.of("UTC"));

        assertEquals("EXPIRED", response.status());
        assertEquals("UTC", response.timeZone());
        assertEquals("OFFERED", WaitlistMapper.toResponse(entry).status());
        assertEquals("Europe/Istanbul", WaitlistMapper.toResponse(entry).timeZone());
    }
}
