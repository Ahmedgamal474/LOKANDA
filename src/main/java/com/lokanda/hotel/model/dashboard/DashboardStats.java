
package com.lokanda.hotel.model.dashboard;

public class DashboardStats {
    private final long totalGuests;
    private final long totalRooms;
    private final long totalBookings;
    private final long pendingBookings;
    private final long currentStays;
    private final long checkInsToday;
    private final long checkOutsToday;
    private final long activeOffers;

    public DashboardStats(long totalGuests, long totalRooms, long totalBookings, long pendingBookings, long currentStays, long checkInsToday, long checkOutsToday, long activeOffers) {
        this.totalGuests = totalGuests;
        this.totalRooms = totalRooms;
        this.totalBookings = totalBookings;
        this.pendingBookings = pendingBookings;
        this.currentStays = currentStays;
        this.checkInsToday = checkInsToday;
        this.checkOutsToday = checkOutsToday;
        this.activeOffers = activeOffers;
    }

    public long getTotalGuests() {
        return totalGuests;
    }

    public long getTotalRooms() {
        return totalRooms;
    }

    public long getTotalBookings() {
        return totalBookings;
    }

    public long getPendingBookings() {
        return pendingBookings;
    }

    public long getCurrentStays() {
        return currentStays;
    }

    public long getCheckInsToday() {
        return checkInsToday;
    }

    public long getCheckOutsToday() {
        return checkOutsToday;
    }

    public long getActiveOffers() {
        return activeOffers;
    }
}
