package com.booking.service;

import com.booking.exception.ValidationException;
import com.booking.repository.ReportRepository;
import com.booking.repository.ReportRepository.CancellationRow;
import com.booking.repository.ReportRepository.PeakHourRow;
import com.booking.repository.ReportRepository.TopUserRow;
import com.booking.repository.ReportRepository.UtilizationRow;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ReportService {

    private static final int OPEN_HOURS_PER_DAY = 12;  
    private static final int MAX_DAYS = 366;

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public List<UtilizationRow> utilization(LocalDate from, LocalDate to) {
        long days = validateRange(from, to);
        return reportRepository.utilization(windowStart(from), windowEnd(to),
                (int) days * OPEN_HOURS_PER_DAY);
    }

    public List<PeakHourRow> peakHours(LocalDate from, LocalDate to) {
        validateRange(from, to);
        return reportRepository.peakHours(windowStart(from), windowEnd(to));
    }

    public List<TopUserRow> topUsers(LocalDate from, LocalDate to) {
        validateRange(from, to);
        return reportRepository.topUsers(windowStart(from), windowEnd(to));
    }

    public List<CancellationRow> cancellationRates(LocalDate from, LocalDate to) {
        validateRange(from, to);
        return reportRepository.cancellationRates(windowStart(from), windowEnd(to));
    }

    // Returns the number of days in the range (both dates included)
    private long validateRange(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new ValidationException("'To' date must not be before 'from' date");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_DAYS) {
            throw new ValidationException("Report range can be at most " + MAX_DAYS + " days");
        }
        return days;
    }

    // Midnight at the start of the first day, in campus time
    private static OffsetDateTime windowStart(LocalDate from) {
        return from.atStartOfDay(BookingService.CAMPUS_ZONE).toOffsetDateTime();
    }

    // Midnight at the END of the last day (exclusive), so the last day is fully included
    private static OffsetDateTime windowEnd(LocalDate to) {
        return to.plusDays(1).atStartOfDay(BookingService.CAMPUS_ZONE).toOffsetDateTime();
    }
}