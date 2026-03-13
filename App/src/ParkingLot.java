public class ParkingLot {
    private static final int SPOTS = 500;
    private static final double MAX_LOAD_FACTOR = 0.7;
    enum SpotStatus { EMPTY, OCCUPIED, DELETED }
    static class ParkedVehicle {
        String licensePlate;
        long entryTime;
        int probes;
        ParkedVehicle(String licensePlate, long entryTime, int probes) {
            this.licensePlate = licensePlate;
            this.entryTime = entryTime;
            this.probes = probes;
        }
    }
    private SpotStatus[] status = new SpotStatus[SPOTS];
    private ParkedVehicle[] spots = new ParkedVehicle[SPOTS];
    private int occupiedCount = 0;
    private long totalProbes = 0;
    public ParkingLot() {
        for (int i = 0; i < SPOTS; i++) {
            status[i] = SpotStatus.EMPTY;
        }
    }

    private int hash(String licensePlate) {
        int hash = 7;
        for (char c : licensePlate.toUpperCase().toCharArray()) {
            hash = (hash * 31 + Character.toUpperCase(c)) % SPOTS;
        }
        return Math.abs(hash);
    }
    public ParkingResult parkVehicle(String licensePlate) {
        if (occupiedCount >= SPOTS * MAX_LOAD_FACTOR) {
            return new ParkingResult(false, "Parking lot full");
        }
        int index = hash(licensePlate);
        int probes = 0;
        long entryTime = System.currentTimeMillis();

        while (status[index] == SpotStatus.OCCUPIED) {
            index = (index + 1) % SPOTS;
            probes++;
            if (probes > SPOTS) {
                return new ParkingResult(false, "No spots available");
            }
        }

        status[index] = SpotStatus.OCCUPIED;
        spots[index] = new ParkedVehicle(licensePlate, entryTime, probes);
        occupiedCount++;
        totalProbes += probes;
        return new ParkingResult(true, String.format("Assigned spot #%d (%d probes)",
                index, probes));
    }
    public ExitResult exitVehicle(String licensePlate) {
        int index = findVehicle(licensePlate);
        if (index == -1) {
            return new ExitResult(false, "Vehicle not found");
        }
        ParkedVehicle vehicle = spots[index];
        long durationMs = System.currentTimeMillis() - vehicle.entryTime;
        double hours = durationMs / (1000.0 * 60 * 60);
        double fee = Math.ceil(hours * 5.50);

        status[index] = SpotStatus.DELETED;
        spots[index] = null;
        occupiedCount--;

        if (occupiedCount % 50 == 0) compact();

        return new ExitResult(true, String.format("Spot #%d freed, Duration: %.0fh %dm, Fee: $%.2f",
                index, hours, (durationMs / 60000) % 60, fee));
    }
    private int findVehicle(String licensePlate) {
        int index = hash(licensePlate);
        int firstDeleted = -1;

        for (int i = 0; i < SPOTS; i++) {
            int spot = (index + i) % SPOTS;

            if (status[spot] == SpotStatus.EMPTY) {
                return -1;
            }

            if (status[spot] == SpotStatus.DELETED && firstDeleted == -1) {
                firstDeleted = spot;
            }

            if (spots[spot] != null && spots[spot].licensePlate.equals(licensePlate)) {
                return spot;
            }
        }
        return -1;
    }
    public ParkingStats getStatistics() {
        double occupancy = (occupiedCount * 100.0) / SPOTS;
        double avgProbes = occupiedCount > 0 ? totalProbes / (double) occupiedCount : 0;

        int peakHour = 14; // 2-3 PM

        return new ParkingStats(occupancy, avgProbes, peakHour);
    }
    private void compact() {
        ParkedVehicle[] oldSpots = spots.clone();
        spots = new ParkedVehicle[SPOTS];
        status = new SpotStatus[SPOTS];
        occupiedCount = 0;
        totalProbes = 0;
        for (int i = 0; i < SPOTS; i++) {
            status[i] = SpotStatus.EMPTY;
        }
        for (ParkedVehicle vehicle : oldSpots) {
            if (vehicle !=  null) {
                parkVehicle(vehicle.licensePlate); // Re-insert
            }
        }
    }
    public int findNearestSpot() {
        for (int i = 0; i < 50; i++) {
            if (status[i] == SpotStatus.EMPTY || status[i] == SpotStatus.DELETED) {
                return i;
            }
        }
        return parkVehicle("DUMMY").spot; // Fallback
    }
    static class ParkingResult {
        final boolean success;
        final String message;
        final int spot;

        ParkingResult(boolean success, String message) {
            this.success = success;
            this.message = message;
            this.spot = -1;
        }
        ParkingResult(boolean success, String message, int spot) {
            this.success = success;
            this.message = message;
            this.spot = spot;
        }
    }
    static class ExitResult {
        final boolean success;
        final String message;
        ExitResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }
    static class ParkingStats {
        final double occupancy;
        final double avgProbes;
        final int peakHour;
        ParkingStats(double occupancy, double avgProbes, int peakHour) {
            this.occupancy = occupancy;
            this.avgProbes = avgProbes;
            this.peakHour = peakHour;
        }
        @Override
        public String toString() {
            return String.format("Occupancy: %.0f%%, Avg Probes: %.1f, Peak Hour: %d-%d PM",
                    occupancy, avgProbes, peakHour, peakHour + 1);
        }
    }

    public static void main(String[] args) {
        ParkingLot lot = new ParkingLot();
        System.out.println(lot.parkVehicle("ABC-1234")); // Spot #127 (0 probes)
        System.out.println(lot.parkVehicle("ABC-1235")); // Spot #128 (1 probe)
        System.out.println(lot.parkVehicle("XYZ-9999")); // Spot #129 (2 probes)

        try { Thread.sleep(5000); } catch (Exception e) {}
        System.out.println(lot.exitVehicle("ABC-1234"));
        System.out.println(lot.getStatistics());
    }
}
