package com.slotly.api.module.booking.service.impl;

import com.slotly.api.common.aop.OwnedPlace;
import com.slotly.api.common.exception.ApiException;
import com.slotly.api.module.booking.dto.request.AppointmentRequest;
import com.slotly.api.module.booking.dto.response.AppointmentResponse;
import com.slotly.api.module.booking.entity.Appointment;
import com.slotly.api.module.booking.entity.AppointmentStatus;
import com.slotly.api.module.booking.mapper.AppointmentMapper;
import com.slotly.api.module.booking.repository.AppointmentRepository;
import com.slotly.api.module.booking.service.AppointmentReservation;
import com.slotly.api.module.booking.service.AvailabilityService;
import com.slotly.api.module.booking.service.BookingCapacityService;
import com.slotly.api.module.booking.service.BookingService;
import com.slotly.api.module.place.entity.Offering;
import com.slotly.api.module.place.entity.Place;
import com.slotly.api.module.place.repository.OfferingRepository;
import com.slotly.api.module.place.repository.PlaceRepository;
import com.slotly.api.module.user.entity.User;
import com.slotly.api.module.user.repository.UserRepository;
import com.slotly.api.module.waitlist.service.WaitlistQueue;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingServiceImpl implements BookingService {
    @PersistenceContext
    private EntityManager entityManager;

    private final PlaceRepository places;
    private final OfferingRepository offerings;
    private final AppointmentRepository appointments;
    private final UserRepository users;
    private final AppointmentReservation reservations;
    private final AvailabilityService availability;
    private final BookingCapacityService capacity;
    private final WaitlistQueue queue;
    private final Clock clock;

    public BookingServiceImpl(
        PlaceRepository places,
        OfferingRepository offerings,
        AppointmentRepository appointments,
        UserRepository users,
        AppointmentReservation reservations,
        AvailabilityService availability,
        BookingCapacityService capacity,
        WaitlistQueue queue,
        Clock clock
    ) {
        this.places = places;
        this.offerings = offerings;
        this.appointments = appointments;
        this.users = users;
        this.reservations = reservations;
        this.availability = availability;
        this.capacity = capacity;
        this.queue = queue;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AppointmentResponse createAppointment(UUID customerId, AppointmentRequest request) {
        Place place = places.findLockedById(request.placeId()).orElseThrow(() -> notFound("Place not found"));
        Offering offering = requireOffering(request.offeringId());
        User customer = users.findById(customerId).orElseThrow(() -> notFound("Customer not found"));
        Appointment appointment = reservations.reserve(customer, place, offering, request.startsAt(), null);
        return AppointmentMapper.toResponse(appointment, availability.timeZone());
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> myAppointments(UUID customerId) {
        var timeZone = availability.timeZone();
        return appointments.findByCustomerIdOrderByStartsAtDesc(customerId)
            .stream()
            .map(appointment -> AppointmentMapper.toResponse(appointment, timeZone))
            .toList();
    }

    @Transactional
    public void cancel(UUID callerId, UUID appointmentId) {
        Appointment appointment = appointments.findById(appointmentId)
            .orElseThrow(() -> notFound("Appointment not found"));
        boolean isCustomer = appointment.getCustomer().getId().equals(callerId);
        boolean isOwner = appointment.getPlace().getOwner().getId().equals(callerId);
        if (!isCustomer && !isOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot cancel this appointment");
        }

        Place place = places.findLockedById(appointment.getPlace().getId())
            .orElseThrow(() -> notFound("Place not found"));
        entityManager.refresh(appointment);

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED
            || !appointment.getStartsAt().isAfter(clock.instant())) {
            throw new ApiException(HttpStatus.CONFLICT, "Only upcoming confirmed appointments can be cancelled");
        }

        appointment.cancel();
        queue.fillReleasedWindow(place, appointment.getStartsAt(), appointment.getEndsAt());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AppointmentResponse reschedule(UUID customerId, UUID appointmentId, Instant startsAt) {
        Appointment appointment = appointments.findById(appointmentId)
            .orElseThrow(() -> notFound("Appointment not found"));
        if (!appointment.getCustomer().getId().equals(customerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot reschedule this appointment");
        }
        Place place = places.findLockedById(appointment.getPlace().getId())
            .orElseThrow(() -> notFound("Place not found"));
        entityManager.refresh(appointment);
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED || !appointment.getStartsAt().isAfter(clock.instant())) {
            throw new ApiException(HttpStatus.CONFLICT, "Only upcoming confirmed appointments can be rescheduled");
        }
        if (appointment.getStartsAt().equals(startsAt)) {
            return AppointmentMapper.toResponse(appointment, availability.timeZone());
        }
        Offering offering = appointment.getOffering();
        availability.ensureBookableOffering(place, offering);
        Instant endsAt = startsAt.plus(Duration.ofMinutes(offering.getDurationMinutes()));
        if (!startsAt.isAfter(clock.instant()) || !availability.isValidServiceSlot(place.getId(), offering, startsAt, endsAt)) {
            throw bad("Appointment must start at an available service time");
        }
        Instant oldStart = appointment.getStartsAt();
        Instant oldEnd = appointment.getEndsAt();
        queue.advanceBeforeBooking(place, startsAt, endsAt);
        if (appointments.existsByCustomerIdAndOfferingIdAndStartsAtAndStatusAndIdNot(
            customerId, offering.getId(), startsAt, AppointmentStatus.CONFIRMED, appointmentId
        )) {
            throw new ApiException(HttpStatus.CONFLICT, "You already have this appointment");
        }
        if (!capacity.hasCapacityWithoutAppointment(place, startsAt, endsAt, appointmentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Place has no capacity for this time");
        }
        appointment.reschedule(startsAt);
        entityManager.flush();
        queue.fillReleasedWindow(place, oldStart, oldEnd);
        return AppointmentMapper.toResponse(appointment, availability.timeZone());
    }

    @Transactional(readOnly = true)
    @OwnedPlace
    public List<AppointmentResponse> ownerAppointments(UUID ownerId, UUID placeId, Instant from, Instant to) {
        if (!from.isBefore(to)) {
            throw bad("Invalid time range");
        }
        var timeZone = availability.timeZone();
        return appointments.findByPlaceIdAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
                placeId,
                from,
                to
            )
            .stream()
            .map(appointment -> AppointmentMapper.toResponse(appointment, timeZone))
            .toList();
    }

    @Transactional
    public AppointmentResponse recordOutcome(UUID ownerId, UUID appointmentId, AppointmentStatus outcome) {
        Appointment appointment = appointments.findById(appointmentId)
            .orElseThrow(() -> notFound("Appointment not found"));
        if (!appointment.getPlace().getOwner().getId().equals(ownerId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Place belongs to another owner");
        }
        places.findLockedById(appointment.getPlace().getId())
            .orElseThrow(() -> notFound("Place not found"));
        entityManager.refresh(appointment);
        try {
            appointment.recordOutcome(outcome, clock.instant());
        } catch (IllegalArgumentException exception) {
            throw bad(exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ApiException(HttpStatus.CONFLICT, exception.getMessage());
        }
        return AppointmentMapper.toResponse(appointment, availability.timeZone());
    }

    private Offering requireOffering(UUID id) {
        return offerings.findById(id).orElseThrow(() -> notFound("Offering not found"));
    }

    private ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    private ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
