package com.slotly.api.module.booking.mapper;

import com.slotly.api.module.booking.dto.response.AppointmentResponse;
import com.slotly.api.module.booking.entity.Appointment;
import java.time.ZoneId;

public final class AppointmentMapper {
    private AppointmentMapper() {
    }

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Europe/Istanbul");

    public static AppointmentResponse toResponse(Appointment appointment) {
        return toResponse(appointment, DEFAULT_ZONE);
    }

    public static AppointmentResponse toResponse(Appointment appointment, ZoneId timeZone) {
        String customerName = appointment.getCustomer().getFirstName()
            + " "
            + appointment.getCustomer().getLastName();
        return new AppointmentResponse(
            appointment.getId(),
            appointment.getCustomer().getId(),
            customerName,
            appointment.getPlace().getId(),
            appointment.getPlace().getName(),
            appointment.getOffering().getId(),
            appointment.getOffering().getName(),
            appointment.getStartsAt(),
            appointment.getEndsAt(),
            appointment.getStatus().name(),
            timeZone.getId()
        );
    }
}
