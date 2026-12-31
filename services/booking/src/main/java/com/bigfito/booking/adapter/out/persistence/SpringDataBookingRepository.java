package com.bigfito.booking.adapter.out.persistence;

import com.bigfito.booking.application.port.BookingRepository;
import com.bigfito.booking.domain.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataBookingRepository extends JpaRepository<Booking, UUID>, BookingRepository {

    @Override
    Booking save(Booking booking);

    @Override
    Optional<Booking> findById(UUID bookingId);
}
