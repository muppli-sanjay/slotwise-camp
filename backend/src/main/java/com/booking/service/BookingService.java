package com.booking.service;

import com.booking.dto.BookWeeklyRequest;
import com.booking.dto.CreateBookingRequest;
import com.booking.dto.JoinWaitlistRequest;
import com.booking.exception.BookingConflictException;
import com.booking.exception.ForbiddenException;
import com.booking.exception.NotFoundException;
import com.booking.exception.ValidationException;
import com.booking.model.Booking;
import com.booking.model.BookingStatus;
import com.booking.model.CancellationResult;
import com.booking.model.FailedOccurrence;
import com.booking.model.RecurringBookingResult;
import com.booking.model.Resource;
import com.booking.model.Role;
import com.booking.model.TimeSlot;
import com.booking.model.User;
import com.booking.model.WaitlistEntry;
import com.booking.model.WaitlistStatus;
import com.booking.repository.BookingRepository;
import com.booking.repository.RecurrenceRepository;
import com.booking.repository.ResourceRepository;
import com.booking.repository.UserRepository;
import com.booking.repository.WaitlistRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import com.booking.dto.RulesResponse;

@Service
public class BookingService {

    public static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter IST_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private static final LocalTime OPEN_TIME = LocalTime.of(8, 0);
    private static final LocalTime CLOSE_TIME = LocalTime.of(20, 0);
    private static final int STUDENT_MAX_SEATS = 10;
    private static final Duration CANCEL_CUTOFF = Duration.ofHours(1);

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;
    private final RecurrenceRepository recurrenceRepository;
    private final WaitlistRepository waitlistRepository;

    public BookingService(BookingRepository bookingRepository, UserRepository userRepository,
                          ResourceRepository resourceRepository,
                          RecurrenceRepository recurrenceRepository,
                          WaitlistRepository waitlistRepository) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.recurrenceRepository = recurrenceRepository;
        this.waitlistRepository = waitlistRepository;
    }

    public Booking book(CreateBookingRequest request) {
        User user = requireUser(request.userId());
        validateTimes(request.startTime(), request.endTime(), user.role());
        Resource resource = requireActiveResource(request.resourceId());
        int seats = resolveSeats(user, resource, request.seats());
        String limit = limitViolation(user);
        if (limit != null) {
            throw new ValidationException(limit);
        }
        // Seat availability is NOT checked here. The PostgreSQL trigger rejects an overbooking and the repository throws BookingConflictException.
        try {
            return bookingRepository.insert(new Booking(0, resource.resourceId(), user.userId(),
                    request.startTime(), request.endTime(), seats, BookingStatus.CONFIRMED, null));
        } catch (BookingConflictException e) {
            throw new BookingConflictException(
                    conflictMessage(resource, request.startTime(), request.endTime(), seats), e);
        }
    }

    // Books the same time slot every week, all-or-nothing, in ONE transaction
    @Transactional
    public RecurringBookingResult bookWeekly(BookWeeklyRequest request) {
        LocalDate firstDate = request.firstDate();
        LocalTime startTime = request.startTime();
        LocalTime endTime = request.endTime();
        int weeks = request.weeks();

        User user = requireUser(request.userId());
        validateTimes(toCampusTime(firstDate, startTime), toCampusTime(firstDate, endTime),
                user.role());
        Resource resource = requireActiveResource(request.resourceId());
        int seats = resolveSeats(user, resource, request.seats());
        // The last week must also be inside the booking window
        LocalDate lastAllowed = LocalDate.now(CAMPUS_ZONE).plusDays(BookingLimits.advanceDays(user.role()));
        if (firstDate.plusWeeks(weeks - 1L).isAfter(lastAllowed)) {
            long fits = ChronoUnit.DAYS.between(firstDate, lastAllowed) / 7 + 1;
            throw new ValidationException("Recurring bookings can run only until " + lastAllowed
                    + ". Starting " + firstDate + ", that allows at most " + fits + " week(s)");
        }
        TransactionStatus tx = TransactionAspectSupport.currentTransactionStatus();

        String rule = "WEEKLY on " + firstDate.getDayOfWeek() + " " + startTime + "-" + endTime;
        int recurrenceId = recurrenceRepository.insert(rule, weeks);
        String reason = seats >= resource.capacity() ? "Slot already booked" : "Not enough free seats";

        List<Booking> created = new ArrayList<>();
        List<FailedOccurrence> failed = new ArrayList<>();

        for (int i = 0; i < weeks; i++) {
            LocalDate date = firstDate.plusWeeks(i);
            Booking booking = new Booking(0, resource.resourceId(), user.userId(),
                    toCampusTime(date, startTime), toCampusTime(date, endTime), seats,
                    BookingStatus.CONFIRMED, recurrenceId);
            String limit = limitViolation(user);
            if (limit != null) {
                failed.add(new FailedOccurrence(date, limit));
                continue;
            }
            Object savepoint = tx.createSavepoint();
            try {
                created.add(bookingRepository.insert(booking));
            } catch (BookingConflictException e) {
                tx.rollbackToSavepoint(savepoint);
                failed.add(new FailedOccurrence(date, reason));
            }
            tx.releaseSavepoint(savepoint);
        }

        if (failed.isEmpty()) {
            return new RecurringBookingResult(true, recurrenceId, created, failed);
        }
        tx.setRollbackOnly();
        return new RecurringBookingResult(false, null, List.of(), failed);
    }

    public Booking getById(int bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking " + bookingId + " not found"));
    }

    public List<Booking> findAll(Integer resourceId) {
        return resourceId == null
                ? bookingRepository.findAll()
                : bookingRepository.findByResource(resourceId);
    }

    // Cancels a booking and promotes waiting users, all in ONE transaction.
    @Transactional
    public CancellationResult cancel(int bookingId, int requestingUserId) {
        Booking booking = getById(bookingId);
        User requester = requireUser(requestingUserId);

        if (booking.userId() != requester.userId() && requester.role() != Role.ADMIN) {
            throw new ForbiddenException("You can cancel only your own bookings");
        }
        if (booking.status() == BookingStatus.CANCELLED) {
            throw new ValidationException("Booking " + bookingId + " is already cancelled");
        }
        
        Resource resource = resourceRepository.findById(booking.resourceId())
                .orElseThrow(() -> new NotFoundException(
                        "Resource " + booking.resourceId() + " not found"));
        OffsetDateTime now = OffsetDateTime.now();

        // Nothing left to free once the booking is over (all roles, including ADMIN)
        if (!booking.endTime().isAfter(now)) {
            throw new ValidationException(
                    "This booking of " + resource.name() + " has already ended");
        }
        // Everyone except an ADMIN must cancel at least 1 hour before the start
        if (requester.role() != Role.ADMIN) {
            OffsetDateTime cutoff = booking.startTime().minus(CANCEL_CUTOFF);
            if (now.isAfter(cutoff)) {
                throw new ValidationException("Cancellation for " + resource.name()
                        + " closed at " + formatIst(cutoff)
                        + " IST (1 hour before the booking starts)");
            }
        }
        if (!bookingRepository.cancel(bookingId)) {
            throw new ValidationException("Booking " + bookingId + " could not be cancelled");
        }

        Booking cancelled = getById(bookingId);
        List<Booking> promoted = promoteFromWaitlist(cancelled);
        return new CancellationResult(cancelled, promoted);
    }

    // Adds the user to the waitlist, but only if the seats are really not available
    public WaitlistEntry joinWaitlist(JoinWaitlistRequest request) {
        User user = requireUser(request.userId());
        validateTimes(request.startTime(), request.endTime(), user.role());
        Resource resource = requireActiveResource(request.resourceId());
        int seats = resolveSeats(user, resource, request.seats());
        // The whole series counts as ONE booking against the daily and monthly limits
        String limit = limitViolation(user);
        if (limit != null) {
            throw new ValidationException(limit);
        }
        int free = resource.capacity()
                - bookingRepository.peakSeatsUsed(resource.resourceId(),
                        request.startTime(), request.endTime());
        if (free >= seats) {
            throw new ValidationException("Those seats are free. Book them directly instead");
        }
        return waitlistRepository.insert(resource.resourceId(), user.userId(),
                request.startTime(), request.endTime(), seats);
    }

    public List<WaitlistEntry> getWaitlist(int resourceId) {
        requireActiveResource(resourceId);
        return waitlistRepository.findWaiting(resourceId);
    }

    public List<TimeSlot> findAvailableSlots(int resourceId, LocalDate date) {
        return findAvailableSlots(resourceId, date, 1);
    }

    // Periods between opening and closing time where at least seatsNeeded seats are free.
    // Time that has already passed is not offered.
    public List<TimeSlot> findAvailableSlots(int resourceId, LocalDate date, int seatsNeeded) {
        Resource resource = requireActiveResource(resourceId);
        if (seatsNeeded < 1 || seatsNeeded > resource.capacity()) {
            throw new ValidationException("Seats must be between 1 and " + resource.capacity()
                    + " for " + resource.name());
        }

        OffsetDateTime dayStart = toCampusTime(date, OPEN_TIME);
        OffsetDateTime dayEnd = toCampusTime(date, CLOSE_TIME);
        OffsetDateTime now = OffsetDateTime.now().truncatedTo(ChronoUnit.MINUTES).plusMinutes(1);
        Instant from = (now.isAfter(dayStart) ? now : dayStart).toInstant();
        Instant to = dayEnd.toInstant();
        if (!from.isBefore(to)) {
            return List.of();   // the whole day is in the past
        }

        List<Booking> booked = bookingRepository.findConfirmedOverlapping(
                resourceId, OffsetDateTime.ofInstant(from, CAMPUS_ZONE), dayEnd);

        // Cut the day at every booking start and end, then look at each piece
        TreeSet<Instant> cuts = new TreeSet<>(List.of(from, to));
        for (Booking b : booked) {
            Instant s = b.startTime().toInstant();
            Instant e = b.endTime().toInstant();
            if (s.isAfter(from) && s.isBefore(to)) cuts.add(s);
            if (e.isAfter(from) && e.isBefore(to)) cuts.add(e);
        }

        List<TimeSlot> free = new ArrayList<>();
        Instant slotStart = null;
        int slotMinFree = 0;
        Instant previous = null;
        for (Instant cut : cuts) {
            if (previous != null) {
                final Instant pieceStart = previous;
                int used = booked.stream()
                        .filter(b -> !b.startTime().toInstant().isAfter(pieceStart)&& b.endTime().toInstant().isAfter(pieceStart))
                        .mapToInt(Booking::seats).sum();
                int seatsFree = resource.capacity() - used;

                if (seatsFree >= seatsNeeded) {
                    // Neighbouring free pieces are merged into one slot
                    if (slotStart == null) {
                        slotStart = pieceStart;
                        slotMinFree = seatsFree;
                    } else {
                        slotMinFree = Math.min(slotMinFree, seatsFree);
                    }
                } else if (slotStart != null) {
                    free.add(slot(slotStart, pieceStart, slotMinFree));
                    slotStart = null;
                }
            }
            previous = cut;
        }
        if (slotStart != null) {
            free.add(slot(slotStart, previous, slotMinFree));
        }
        return free;
    }

    // Runs inside the cancel transaction. Tries each waiting entry in order of arrival.
    private List<Booking> promoteFromWaitlist(Booking cancelled) {
        TransactionStatus tx = TransactionAspectSupport.currentTransactionStatus();
        List<Booking> promoted = new ArrayList<>();

        List<WaitlistEntry> candidates = waitlistRepository.findWaitingOverlapping(
                cancelled.resourceId(), cancelled.startTime(), cancelled.endTime());

        for (WaitlistEntry entry : candidates) {
            if (entry.start().isBefore(OffsetDateTime.now())) {
                waitlistRepository.updateStatus(entry.waitlistId(), WaitlistStatus.EXPIRED);
            // Someone who is at a limit keeps waiting
            User waiting = userRepository.findById(entry.userId()).orElse(null);
            if (waiting == null || limitViolation(waiting) != null) {
                continue;
            }
                continue;
            }

            Object savepoint = tx.createSavepoint();
            try {
                Booking booking = bookingRepository.insert(new Booking(0, entry.resourceId(),
                        entry.userId(), entry.start(), entry.end(), entry.seats(),
                        BookingStatus.CONFIRMED, null));
                waitlistRepository.updateStatus(entry.waitlistId(), WaitlistStatus.PROMOTED);
                promoted.add(booking);
            } catch (BookingConflictException e) {
                // Not enough free seats for this entry yet. Undo only this attempt.
                tx.rollbackToSavepoint(savepoint);
            }
            tx.releaseSavepoint(savepoint);
        }
        return promoted;
    }

    // STUDENT: must give a number of seats, never the whole room.
    // STAFF / ADMIN: a number of seats, or null for the whole room.
    private int resolveSeats(User user, Resource resource, Integer seats) {
        if (resource.capacity() == 1) {
            return 1;   // a book or a piece of equipment: one unit, one holder
        }
        int capacity = resource.capacity();

        if (user.role() == Role.STUDENT) {
            int limit = Math.min(STUDENT_MAX_SEATS, Math.max(1, capacity / 2));
            if (seats == null) {
                throw new ValidationException(
                        "Please enter the number of seats you need (up to " + limit + ")");
            }
            if (seats < 1 || seats > limit) {
                throw new ValidationException("Students can book 1 to " + limit
                        + " seats of " + resource.name() + " at a time");
            }
            return seats;
        }

        if (seats == null) {
            return capacity;
        }
        if (seats < 1 || seats > capacity) {
            throw new ValidationException(
                    "Seats must be between 1 and " + capacity + " for " + resource.name());
        }
        return seats;
    }

    private String conflictMessage(Resource resource, OffsetDateTime start, OffsetDateTime end,
                                   int seats) {
        int free = Math.max(0, resource.capacity()
                - bookingRepository.peakSeatsUsed(resource.resourceId(), start, end));
        String when = formatIst(start) + " and " + formatIst(end) + " IST";

        if (seats >= resource.capacity()) {
            return resource.name() + " is already booked between " + when;
        }
        if (free == 0) {
            return resource.name() + " is fully booked between " + when;
        }
        return resource.name() + " has only " + free + " free seat" + (free == 1 ? "" : "s")
                + " between " + when + " (you asked for " + seats + ")";
    }

    private void validateTimes(OffsetDateTime start, OffsetDateTime end, Role role) {
        if (!end.isAfter(start)) {
            throw new ValidationException("End time must be after start time");
        }
        if (start.isBefore(OffsetDateTime.now())) {
            throw new ValidationException("Cannot book a time in the past");
        }
        checkWithinWindow(start.atZoneSameInstant(CAMPUS_ZONE).toLocalDate(), role);
        ZonedDateTime campusStart = start.atZoneSameInstant(CAMPUS_ZONE);
        ZonedDateTime campusEnd = end.atZoneSameInstant(CAMPUS_ZONE);

        if (!campusStart.toLocalDate().equals(campusEnd.toLocalDate())) {
            throw new ValidationException("A booking must start and end on the same day");
        }
        if (campusStart.toLocalTime().isBefore(OPEN_TIME)
                || campusEnd.toLocalTime().isAfter(CLOSE_TIME)) {
            throw new ValidationException(
                    "Bookings are allowed only between " + OPEN_TIME + " and " + CLOSE_TIME);
        }

        Duration max = Duration.ofHours(BookingLimits.maxDurationHours(role));
        if (Duration.between(start, end).compareTo(max) > 0) {
            throw new ValidationException(
                    "Maximum booking duration for " + role + " is " + max.toHours() + " hours");
        }
    }
    // Used by the slot search too, so far-future dates are refused everywhere
    public void checkWithinWindow(LocalDate date, Role role) {
        int days = BookingLimits.advanceDays(role);
        LocalDate last = LocalDate.now(CAMPUS_ZONE).plusDays(days);
        if (date.isAfter(last)) {
            throw new ValidationException(
                    "You can book only " + days + " days ahead (until " + last + ")");
        }
    }

    // null = fine, otherwise the reason. Counts bookings MADE today / this month,
    // whatever date the slot is for. ADMIN has no limit.
    private String limitViolation(User user) {
        if (user.role() == Role.ADMIN) {
            return null;
        }
        LocalDate today = LocalDate.now(CAMPUS_ZONE);
        LocalDate firstOfMonth = today.withDayOfMonth(1);
        int daily = BookingLimits.dailyLimit(user.role());
        int monthly = BookingLimits.monthlyLimit(user.role());

        if (countCreated(user.userId(), firstOfMonth, firstOfMonth.plusMonths(1)) >= monthly) {
            return "Monthly limit reached: " + user.role() + " can make " + monthly
                    + " bookings per month. Contact "
                    + (user.role() == Role.STUDENT ? "Staff" : "Admin") + " if you need more";
        }
        if (countCreated(user.userId(), today, today.plusDays(1)) >= daily) {
            return "Daily limit reached: " + user.role() + " can make Only " + daily
                    + " bookings per day. Try again tomorrow";
        }
        return null;
    }

    private int countCreated(int userId, LocalDate from, LocalDate toExclusive) {
        return bookingRepository.countCreatedBetween(userId,
                toCampusTime(from, LocalTime.MIDNIGHT), toCampusTime(toExclusive, LocalTime.MIDNIGHT));
    }

    // The rules and the current usage of one user, for the header counter in React
    public RulesResponse rulesFor(int userId) {
        User user = requireUser(userId);
        Role role = user.role();
        boolean admin = role == Role.ADMIN;
        LocalDate today = LocalDate.now(CAMPUS_ZONE);
        LocalDate firstOfMonth = today.withDayOfMonth(1);

        return new RulesResponse(role, BookingLimits.maxDurationHours(role),
                admin ? null : BookingLimits.dailyLimit(role),
                admin ? null : BookingLimits.monthlyLimit(role),
                countCreated(userId, today, today.plusDays(1)),
                countCreated(userId, firstOfMonth, firstOfMonth.plusMonths(1)),
                BookingLimits.advanceDays(role),
                today.plusDays(BookingLimits.advanceDays(role)),
                (int) CANCEL_CUTOFF.toMinutes());
    }
    private User requireUser(int userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " not found"));
    }

    private Resource requireActiveResource(int resourceId) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new NotFoundException("Resource " + resourceId + " not found"));
        if (!resource.active()) {
            throw new ValidationException("Resource '" + resource.name() + "' is not active");
        }
        return resource;
    }

    private static TimeSlot slot(Instant start, Instant end, int seatsFree) {
        return new TimeSlot(OffsetDateTime.ofInstant(start, CAMPUS_ZONE),OffsetDateTime.ofInstant(end, CAMPUS_ZONE), seatsFree);
    }

    private static String formatIst(OffsetDateTime time) {
        return time.atZoneSameInstant(CAMPUS_ZONE).format(IST_FORMAT);
    }

    private static OffsetDateTime toCampusTime(LocalDate date, LocalTime time) {
        return date.atTime(time).atZone(CAMPUS_ZONE).toOffsetDateTime();
    }
}