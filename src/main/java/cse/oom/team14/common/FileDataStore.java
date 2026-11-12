package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FileDataStore implements DataStore {
    private static final String SEATS_FILE = "seats.dat";
    private static final String MEMBERS_FILE = "members.dat";
    private static final String ORDERS_FILE = "orders.dat";
    private static final String RESERVATIONS_FILE = "reservations.dat";
    private static final String COMMAND_LOG_FILE = "command.log";

    private static final Map<Path, Object> LOCKS = new ConcurrentHashMap<>();

    private final Path dataDir;
    private final Object lock;

    protected FileDataStore(Path dataDir) {
        if (dataDir == null) throw new IllegalArgumentException("dataDir must not be null");
        this.dataDir = dataDir.toAbsolutePath().normalize();
        this.lock = LOCKS.computeIfAbsent(this.dataDir, key -> new Object());
    }

    public Path dataDir() {
        return dataDir;
    }

    @Override
    public String location() {
        return dataDir.toString();
    }

    @Override public void saveSeats(List<Seat> seats) throws IOException {
        synchronized (lock) { saveList(SEATS_FILE, seats); }
    }
    @Override public List<Seat> loadSeats() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadList(SEATS_FILE); }
    }

    @Override public void saveMembers(List<Member> members) throws IOException {
        synchronized (lock) { saveList(MEMBERS_FILE, members); }
    }
    @Override public List<Member> loadMembers() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadList(MEMBERS_FILE); }
    }

    @Override public void saveOrders(List<Order> orders) throws IOException {
        synchronized (lock) { saveList(ORDERS_FILE, orders); }
    }
    @Override public List<Order> loadOrders() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadList(ORDERS_FILE); }
    }

    @Override public void saveReservations(List<Reservation> reservations) throws IOException {
        synchronized (lock) { saveList(RESERVATIONS_FILE, reservations); }
    }
    @Override public List<Reservation> loadReservations() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadList(RESERVATIONS_FILE); }
    }

    @Override
    public void appendCommandLog(String line) throws IOException {
        synchronized (lock) {
            Files.createDirectories(dataDir);
            try (Writer w = new OutputStreamWriter(
                    new FileOutputStream(dataDir.resolve(COMMAND_LOG_FILE).toFile(), true), StandardCharsets.UTF_8)) {
                w.write(LocalDateTime.now() + " | " + line + System.lineSeparator());
            }
        }
    }

    @Override
    public List<String> readCommandLog() throws IOException {
        synchronized (lock) {
            Path log = dataDir.resolve(COMMAND_LOG_FILE);
            if (!Files.exists(log)) {
                return new ArrayList<>();
            }
            return new ArrayList<>(Files.readAllLines(log, StandardCharsets.UTF_8));
        }
    }

    private <T extends Serializable> void saveList(String fileName, List<T> items) throws IOException {
        Files.createDirectories(dataDir);
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(dataDir.resolve(fileName).toFile()))) {
            oos.writeObject(new ArrayList<>(items));
        }
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> loadList(String fileName) throws IOException, ClassNotFoundException {
        Path file = dataDir.resolve(fileName);
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file.toFile()))) {
            return (List<T>) ois.readObject();
        }
    }
}
