package com.deskhub.service;

import com.deskhub.dto.CheckoutBookingRequest;
import com.deskhub.dto.CreateBookingRequest;
import com.deskhub.dto.ExtendBookingRequest;
import com.deskhub.exception.ApiException;
import com.deskhub.model.Booking;
import com.deskhub.model.BookingStatus;
import com.deskhub.model.ExtensionHistory;
import com.deskhub.model.Zone;
import com.deskhub.model.ZoneType;
import com.deskhub.repository.BookingRepository;
import com.deskhub.repository.ExtensionHistoryRepository;
import com.deskhub.repository.ZoneRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
  public static final int MAX_BOOKING_DAYS = 14;
  public static final int MAX_EXTENSIONS = 3;
  public static final int MAX_CUSTOMER_ACTIVE_DAYS = 20;
  public static final int MAX_OVERSTAY_CHARGE_DAYS = 3;
  public static final int LOST_CARD_FEE = 200_000;
  private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.RESERVED, BookingStatus.ACTIVE);

  private final BookingRepository bookingRepository;
  private final ZoneRepository zoneRepository;
  private final ExtensionHistoryRepository extensionHistoryRepository;
  private final String configuredToday;

  public BookingService(
      BookingRepository bookingRepository,
      ZoneRepository zoneRepository,
      ExtensionHistoryRepository extensionHistoryRepository,
      @Value("${deskhub.today:2026-12-15}") String configuredToday) {
    this.bookingRepository = bookingRepository;
    this.zoneRepository = zoneRepository;
    this.extensionHistoryRepository = extensionHistoryRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  /** Number of days of a period, counting both the first and the last day. */
  public static int lengthOf(LocalDate startDate, LocalDate endDate) {
    return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
  }

  public List<Zone> listZones() {
    return zoneRepository.findAllByOrderByIdAsc();
  }

  public List<Booking> listBookings(String statusFilter, String zoneTypeFilter, String keyword) {
    BookingStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = BookingStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    ZoneType zoneType = null;
    if (zoneTypeFilter != null && !zoneTypeFilter.isEmpty()) {
      try {
        zoneType = ZoneType.valueOf(zoneTypeFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid zoneType filter");
      }
    }

    String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);

    List<Booking> bookings = bookingRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final BookingStatus targetStatus = status;
      bookings = bookings.stream().filter(b -> b.getStatus() == targetStatus).toList();
    }
    if (zoneType != null) {
      final ZoneType targetZoneType = zoneType;
      bookings = bookings.stream().filter(b -> b.getZone().getZoneType() == targetZoneType).toList();
    }
    if (!normalizedKeyword.isEmpty()) {
      bookings = bookings.stream()
          .filter(b -> b.getCustomerName().toLowerCase(Locale.ROOT).contains(normalizedKeyword))
          .toList();
    }
    return bookings;
  }

  public Booking checkIn(Long bookingId) {
    Booking booking = bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    if (booking.getStatus() != BookingStatus.RESERVED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only RESERVED bookings can be checked in");
    }
    LocalDate today = getToday();
    if (today.isBefore(booking.getStartDate()) || today.isAfter(booking.getEndDate())) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in is only allowed within the booking period");
    }
    booking.setStatus(BookingStatus.ACTIVE);
    return bookingRepository.save(booking);
  }

  /** True when on at least one day of the period every seat of the zone is held by other bookings. */
  private boolean isZoneFull(Zone zone, LocalDate start, LocalDate end, Long excludedBookingId) {
    List<Booking> holding = bookingRepository.findByZoneIdAndStatusIn(zone.getId(), ACTIVE_STATUSES);
    for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
      final LocalDate current = day;
      long used = holding.stream()
          .filter(other -> excludedBookingId == null || !other.getId().equals(excludedBookingId))
          .filter(other -> !other.getStartDate().isAfter(current) && !other.getEndDate().isBefore(current))
          .count();
      if (used >= zone.getSeatCount()) {
        return true;
      }
    }
    return false;
  }

  private int parseExtraDays(Object rawExtraDays) {
    if (rawExtraDays == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays must be an integer between 1 and 10");
    }
    long value;
    if (rawExtraDays instanceof Integer i) {
      value = i;
    } else if (rawExtraDays instanceof Long l) {
      value = l;
    } else {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays must be an integer between 1 and 10");
    }
    if (value < 1 || value > 10) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays must be an integer between 1 and 10");
    }
    return (int) value;
  }

  @Transactional
  public Map<String, Object> extendBooking(Long bookingId, ExtendBookingRequest request) {
    int extraDays = parseExtraDays(request == null ? null : request.getExtraDays());

    Booking booking = bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    if (booking.getStatus() != BookingStatus.RESERVED && booking.getStatus() != BookingStatus.ACTIVE) {
      throw new ApiException(HttpStatus.CONFLICT, "Only RESERVED or ACTIVE bookings can be extended");
    }
    LocalDate today = getToday();
    if (booking.getEndDate().isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Expired booking cannot be extended; please check out");
    }
    if (booking.getExtensionCount() >= MAX_EXTENSIONS) {
      throw new ApiException(HttpStatus.CONFLICT, "Booking has reached the maximum of 3 extensions");
    }

    LocalDate previousEndDate = booking.getEndDate();
    LocalDate newEndDate = previousEndDate.plusDays(extraDays);

    List<Booking> customerActiveBookings =
        bookingRepository.findByCustomerNameAndStatusIn(booking.getCustomerName(), ACTIVE_STATUSES);
    int totalCustomerDays = customerActiveBookings.stream()
        .mapToInt(b -> lengthOf(b.getStartDate(), b.getId().equals(bookingId) ? newEndDate : b.getEndDate()))
        .sum();
    if (totalCustomerDays > MAX_CUSTOMER_ACTIVE_DAYS) {
      throw new ApiException(HttpStatus.CONFLICT, "Customer active/reserved booking days cannot exceed 20 days");
    }

    if (isZoneFull(booking.getZone(), previousEndDate.plusDays(1), newEndDate, bookingId)) {
      throw new ApiException(HttpStatus.CONFLICT, "The zone has no free seat on at least one extended day");
    }

    int dailyRate = booking.getZone().getDailyRate();
    int firstTierDays = Math.min(extraDays, 5);
    int secondTierDays = Math.max(0, extraDays - 5);
    int fee = firstTierDays * dailyRate + (int) Math.round(secondTierDays * dailyRate * 0.7);

    booking.setEndDate(newEndDate);
    booking.setExtensionCount(booking.getExtensionCount() + 1);
    booking.setExtensionFee(booking.getExtensionFee() + fee);
    Booking saved = bookingRepository.save(booking);

    ExtensionHistory historyEntry = new ExtensionHistory();
    historyEntry.setBookingId(bookingId);
    historyEntry.setPreviousEndDate(previousEndDate);
    historyEntry.setNewEndDate(newEndDate);
    historyEntry.setExtraDays(extraDays);
    historyEntry.setFee(fee);
    historyEntry.setExtendedAt(today);
    extensionHistoryRepository.save(historyEntry);

    List<ExtensionHistory> history = extensionHistoryRepository.findByBookingIdOrderByIdAsc(bookingId);
    return Map.of("booking", saved, "fee", fee, "history", history);
  }

  public List<ExtensionHistory> getExtensionHistory(Long bookingId) {
    if (!bookingRepository.existsById(bookingId)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Booking not found");
    }
    return extensionHistoryRepository.findByBookingIdOrderByIdAsc(bookingId);
  }

  public Booking checkoutBooking(Long bookingId, CheckoutBookingRequest request) {
    if (request == null || !(request.getCardReturned() instanceof Boolean cardReturned)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "cardReturned must be a boolean (true or false)");
    }

    Booking booking = bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
    if (booking.getStatus() != BookingStatus.ACTIVE) {
      throw new ApiException(HttpStatus.CONFLICT, "Only ACTIVE bookings can be checked out");
    }

    LocalDate today = getToday();
    long rawOverstay = ChronoUnit.DAYS.between(booking.getEndDate(), today);
    int overstayDays = (int) Math.max(0, rawOverstay);
    int chargedOverstayDays = Math.min(overstayDays, MAX_OVERSTAY_CHARGE_DAYS);
    int overstayFee = chargedOverstayDays * booking.getZone().getDailyRate();
    int cardFee = cardReturned ? 0 : LOST_CARD_FEE;
    int totalFee = overstayFee + cardFee;

    int deposit = booking.getDeposit();
    int refundAmount = deposit >= totalFee ? deposit - totalFee : 0;
    int extraCharge = deposit < totalFee ? totalFee - deposit : 0;

    booking.setOverstayFee(overstayFee);
    booking.setCardFee(cardFee);
    booking.setRefundAmount(refundAmount);
    booking.setExtraCharge(extraCharge);
    booking.setStatus(BookingStatus.COMPLETED);
    booking.setCheckoutDate(today);
    return bookingRepository.save(booking);
  }

  public Map<String, Object> getMonthlyReport(String rawMonth) {
    if (rawMonth == null || !rawMonth.matches("^\\d{4}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "month must be in YYYY-MM format");
    }
    YearMonth targetMonth;
    try {
      targetMonth = YearMonth.parse(rawMonth);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "month is not a valid calendar month");
    }

    List<Booking> completedInMonth = bookingRepository.findAllByOrderByIdAsc().stream()
        .filter(b -> b.getStatus() == BookingStatus.COMPLETED && b.getCheckoutDate() != null)
        .filter(b -> YearMonth.from(b.getCheckoutDate()).equals(targetMonth))
        .toList();

    List<Map<String, Object>> groups = new ArrayList<>();
    int totalBookings = 0;
    int totalRevenue = 0;

    for (ZoneType zoneType : ZoneType.values()) {
      List<Booking> groupBookings = completedInMonth.stream()
          .filter(b -> b.getZone().getZoneType() == zoneType)
          .toList();
      int count = groupBookings.size();
      int revenue = groupBookings.stream()
          .mapToInt(b -> b.getBookingFee() + b.getExtensionFee() + b.getOverstayFee() + b.getCardFee())
          .sum();
      totalBookings += count;
      totalRevenue += revenue;
      groups.add(Map.of(
          "zoneType", zoneType.name(),
          "bookingCount", count,
          "revenue", revenue));
    }

    return Map.of(
        "month", targetMonth.toString(),
        "groups", groups,
        "totalBookings", totalBookings,
        "totalRevenue", totalRevenue);
  }

  public Booking createBooking(CreateBookingRequest request) {
    if (request == null || request.getCustomerName() == null || request.getCustomerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "customerName is required");
    }
    if (request.getZoneId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "zoneId is required");
    }
    Zone zone = zoneRepository.findById(request.getZoneId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Zone not found"));
    LocalDate startDate = parseStrictDate(request.getStartDate(), "startDate");
    LocalDate endDate = parseStrictDate(request.getEndDate(), "endDate");
    if (startDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startDate cannot be in the past");
    }
    if (endDate.isBefore(startDate)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "endDate cannot be before startDate");
    }
    int days = lengthOf(startDate, endDate);
    if (days > MAX_BOOKING_DAYS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A booking lasts at most 14 days");
    }
    if (isZoneFull(zone, startDate, endDate, null)) {
      throw new ApiException(HttpStatus.CONFLICT, "The zone has no free seat on at least one day of this period");
    }

    Booking booking = new Booking();
    booking.setZone(zone);
    booking.setCustomerName(request.getCustomerName().trim());
    booking.setStartDate(startDate);
    booking.setEndDate(endDate);
    booking.setBookingFee(days * zone.getDailyRate());
    booking.setDeposit(zone.getDeposit());
    booking.setStatus(BookingStatus.RESERVED);
    return bookingRepository.save(booking);
  }
}
