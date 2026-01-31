package app;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** In-memory domain + business rules (no DB). */
public final class Domain {

    private Domain() {}

    /* =======================
       Roles / Users
       ======================= */
    public enum Role { ADMIN, CUSTOMER }

    public static final class AppUser {
        private final String id;
        private final String name;
        private final String username;
        private final Role role;

        public AppUser(String id, String name, String username, Role role) {
            this.id = requireNonBlank(id, "id");
            this.name = requireNonBlank(name, "name");
            this.username = requireNonBlank(username, "username");
            this.role = Objects.requireNonNull(role, "role");
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getUsername() { return username; }
        public Role getRole() { return role; }

        @Override public String toString() { return name + " (" + username + ")"; }
    }

    /* =======================
       Vehicles
       ======================= */
    public static abstract class Vehicle implements Comparable<Vehicle> {
        private final String id;
        private final String brand;
        private final String model;
        private final int year;
        private final double dailyRate;
        private boolean available = true;

        protected Vehicle(String id, String brand, String model, int year, double dailyRate) {
            this.id = requireNonBlank(id, "id");
            this.brand = requireNonBlank(brand, "brand");
            this.model = requireNonBlank(model, "model");
            this.year = year;
            this.dailyRate = dailyRate;
        }

        public abstract String getType();

        public String getId() { return id; }
        public String getBrand() { return brand; }
        public String getModel() { return model; }
        public int getYear() { return year; }
        public double getDailyRate() { return dailyRate; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }

        public double costForDays(long days) { return dailyRate * days; }

        @Override
        public int compareTo(Vehicle other) {
            int t = this.getType().compareToIgnoreCase(other.getType());
            if (t != 0) return t;
            int b = this.brand.compareToIgnoreCase(other.brand);
            if (b != 0) return b;
            return this.id.compareToIgnoreCase(other.id);
        }

        @Override public String toString() { return id + " • " + brand + " " + model; }
    }

    public static final class Car extends Vehicle {
        private final int seats;
        private final boolean automatic;

        public Car(String id, String brand, String model, int year, double dailyRate, int seats, boolean automatic) {
            super(id, brand, model, year, dailyRate);
            this.seats = seats;
            this.automatic = automatic;
        }

        @Override public String getType() { return "Car"; }
        public int getSeats() { return seats; }
        public boolean isAutomatic() { return automatic; }

        @Override public double costForDays(long days) {
            double base = super.costForDays(days);
            return automatic ? base * 1.10 : base;
        }
    }

    public static final class Bike extends Vehicle {
        private final boolean electric;

        public Bike(String id, String brand, String model, int year, double dailyRate, boolean electric) {
            super(id, brand, model, year, dailyRate);
            this.electric = electric;
        }

        @Override public String getType() { return "Bike"; }
        public boolean isElectric() { return electric; }

        @Override public double costForDays(long days) {
            double base = super.costForDays(days);
            return electric ? base * 1.15 : base;
        }
    }

    public static final class Van extends Vehicle {
        private final double cargoM3;

        public Van(String id, String brand, String model, int year, double dailyRate, double cargoM3) {
            super(id, brand, model, year, dailyRate);
            this.cargoM3 = cargoM3;
        }

        @Override public String getType() { return "Van"; }
        public double getCargoM3() { return cargoM3; }

        @Override public double costForDays(long days) {
            double base = super.costForDays(days);
            return base * (1.0 + Math.min(cargoM3, 30.0) / 100.0);
        }
    }

    /* =======================
       Booking Requests
       ======================= */
    public enum BookingStatus { PENDING, APPROVED, REJECTED, CANCELED, CLOSED }

    public static final class Booking {
        private final String id;
        private final String customerId;
        private final String customerName;
        private final String vehicleId;
        private final String vehicleLabel;
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final double total;
        private BookingStatus status = BookingStatus.PENDING;

        public Booking(String id, String customerId, String customerName,
                       String vehicleId, String vehicleLabel,
                       LocalDate startDate, LocalDate endDate, double total) {
            this.id = id;
            this.customerId = customerId;
            this.customerName = customerName;
            this.vehicleId = vehicleId;
            this.vehicleLabel = vehicleLabel;
            this.startDate = startDate;
            this.endDate = endDate;
            this.total = total;
        }

        public String getId() { return id; }
        public String getCustomerId() { return customerId; }
        public String getCustomerName() { return customerName; }
        public String getVehicleId() { return vehicleId; }
        public String getVehicleLabel() { return vehicleLabel; }
        public LocalDate getStartDate() { return startDate; }
        public LocalDate getEndDate() { return endDate; }
        public double getTotal() { return total; }

        public BookingStatus getStatus() { return status; }
        public void setStatus(BookingStatus status) { this.status = status; }
    }

    /* =======================
       System (in-memory)
       ======================= */
    public static final class VehicleRentalSystem {
        private final ObservableList<Vehicle> vehicles = FXCollections.observableArrayList();
        private final ObservableList<AppUser> customers = FXCollections.observableArrayList();
        private final ObservableList<Booking> bookings = FXCollections.observableArrayList();
        private final AtomicInteger userCounter = new AtomicInteger(1);

        public ObservableList<Vehicle> vehicles() { return vehicles; }
        public ObservableList<AppUser> customers() { return customers; }
        public ObservableList<Booking> bookings() { return bookings; }

        public AppUser login(String name, String username) {
            String u = requireNonBlank(username, "username").toLowerCase(Locale.ROOT);
            Role role = u.equals("admin") ? Role.ADMIN : Role.CUSTOMER;

            if (role == Role.ADMIN) {
                return new AppUser("ADMIN", name.trim(), username.trim(), Role.ADMIN);
            }

            // Customer: reuse if exists by username
            Optional<AppUser> existing = customers.stream()
                    .filter(c -> c.getUsername().equalsIgnoreCase(username.trim()))
                    .findFirst();

            if (existing.isPresent()) {
                return existing.get();
            }

            AppUser created = new AppUser("U-" + userCounter.getAndIncrement(), name.trim(), username.trim(), Role.CUSTOMER);
            customers.add(created);
            return created;
        }

        public void addVehicle(Vehicle v) {
            if (vehicles.stream().anyMatch(x -> x.getId().equalsIgnoreCase(v.getId())))
                throw new IllegalArgumentException("Vehicle already exists: " + v.getId());
            vehicles.add(v);
            Collections.sort(vehicles);
        }

        public double previewTotal(Vehicle v, LocalDate start, LocalDate end) {
            validateDates(start, end);
            long days = Math.max(1, ChronoUnit.DAYS.between(start, end) + 1);
            return v.costForDays(days);
        }

        /** Customer creates a PENDING request. */
        public Booking requestRent(AppUser customer, Vehicle v, LocalDate start, LocalDate end) {
            if (customer.getRole() != Role.CUSTOMER)
                throw new IllegalStateException("Only customers can request rent.");
            if (!v.isAvailable())
                throw new IllegalStateException("Vehicle is not available right now.");

            validateDates(start, end);

            String id = "BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
            double total = previewTotal(v, start, end);
            Booking b = new Booking(id, customer.getId(), customer.getName(),
                    v.getId(), v.getBrand() + " " + v.getModel(), start, end, total);

            bookings.add(b);
            return b;
        }

        /** Admin approves a pending request -> vehicle becomes unavailable. */
        public void approve(String bookingId) {
            Booking b = findBooking(bookingId);
            if (b.getStatus() != BookingStatus.PENDING)
                throw new IllegalStateException("Only PENDING requests can be approved.");

            Vehicle v = findVehicle(b.getVehicleId());
            if (!v.isAvailable()) {
                throw new IllegalStateException("Vehicle already rented (not available).");
            }
            v.setAvailable(false);
            b.setStatus(BookingStatus.APPROVED);
        }

        /** Admin rejects a pending request. */
        public void reject(String bookingId) {
            Booking b = findBooking(bookingId);
            if (b.getStatus() != BookingStatus.PENDING)
                throw new IllegalStateException("Only PENDING requests can be rejected.");
            b.setStatus(BookingStatus.REJECTED);
        }

        /** Customer cancels own pending request. */
        public void cancelByCustomer(AppUser customer, String bookingId) {
            Booking b = findBooking(bookingId);
            if (!b.getCustomerId().equals(customer.getId()))
                throw new IllegalStateException("You can only cancel your own requests.");
            if (b.getStatus() != BookingStatus.PENDING)
                throw new IllegalStateException("Only PENDING requests can be canceled.");
            b.setStatus(BookingStatus.CANCELED);
        }

        /** Admin returns a vehicle for an approved booking -> closes it. */
        public void returnVehicle(String bookingId) {
            Booking b = findBooking(bookingId);
            if (b.getStatus() != BookingStatus.APPROVED)
                throw new IllegalStateException("Only APPROVED rentals can be returned.");
            Vehicle v = findVehicle(b.getVehicleId());
            v.setAvailable(true);
            b.setStatus(BookingStatus.CLOSED);
        }

        public List<Booking> bookingsForCustomer(AppUser customer) {
            return bookings.stream().filter(b -> b.getCustomerId().equals(customer.getId())).toList();
        }

        public List<Booking> pendingBookings() {
            return bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).toList();
        }

        public List<Booking> activeBookings() {
            return bookings.stream().filter(b -> b.getStatus() == BookingStatus.APPROVED).toList();
        }

        private Booking findBooking(String id) {
            return bookings.stream().filter(b -> b.getId().equalsIgnoreCase(id))
                    .findFirst().orElseThrow(() -> new NoSuchElementException("Booking not found: " + id));
        }

        private Vehicle findVehicle(String id) {
            return vehicles.stream().filter(v -> v.getId().equalsIgnoreCase(id))
                    .findFirst().orElseThrow(() -> new NoSuchElementException("Vehicle not found: " + id));
        }

        private static void validateDates(LocalDate start, LocalDate end) {
            if (start == null || end == null) throw new IllegalArgumentException("Start/end dates are required.");
            if (end.isBefore(start)) throw new IllegalArgumentException("End date cannot be before start date.");
        }
    }

    /* =======================
       Helpers
       ======================= */
    private static String requireNonBlank(String v, String name) {
        if (v == null || v.trim().isEmpty()) throw new IllegalArgumentException("Field '" + name + "' is required.");
        return v.trim();
    }
}
