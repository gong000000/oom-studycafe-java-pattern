package cse.oom.team14.common.singleton;

import cse.oom.team14.common.DataStore;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.io.File;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class DataManager implements DataStore {
    public static final String DATA_DIR_PROPERTY = "studycafe.data.dir";
    private static final String DEFAULT_DATA_DIR = "data";
    private static final String SEATS_FILE = "seats.dat";
    private static final String MEMBERS_FILE = "members.dat";
    private static final String ORDERS_FILE = "orders.dat";
    private static final String RESERVATIONS_FILE = "reservations.dat";
    private static final String COMMAND_LOG_FILE = "command.log";

    private DataManager() {
    }

    private static class Holder {
        static final DataManager INSTANCE = new DataManager();
    }

    public static DataManager getInstance() {
        return Holder.INSTANCE;
    }

    @Override public synchronized void saveSeats(List<Seat> seats) throws IOException { saveList(SEATS_FILE, seats); }
    @Override public synchronized List<Seat> loadSeats() throws IOException, ClassNotFoundException { return loadList(SEATS_FILE); }

    @Override public synchronized void saveMembers(List<Member> members) throws IOException { saveList(MEMBERS_FILE, members); }
    @Override public synchronized List<Member> loadMembers() throws IOException, ClassNotFoundException { return loadList(MEMBERS_FILE); }

    @Override public synchronized void saveOrders(List<Order> orders) throws IOException { saveList(ORDERS_FILE, orders); }
    @Override public synchronized List<Order> loadOrders() throws IOException, ClassNotFoundException { return loadList(ORDERS_FILE); }

    @Override public synchronized void saveReservations(List<Reservation> reservations) throws IOException { saveList(RESERVATIONS_FILE, reservations); }
    @Override public synchronized List<Reservation> loadReservations() throws IOException, ClassNotFoundException { return loadList(RESERVATIONS_FILE); }

    @Override
    public synchronized void appendCommandLog(String line) throws IOException {
        File dir = dataDir();
        dir.mkdirs();
        try (Writer w = new OutputStreamWriter(
                new FileOutputStream(new File(dir, COMMAND_LOG_FILE), true), StandardCharsets.UTF_8)) {
            w.write(LocalDateTime.now() + " | " + line + System.lineSeparator());
        }
    }

    @Override
    public synchronized List<String> readCommandLog() throws IOException {
        File f = new File(dataDir(), COMMAND_LOG_FILE);
        if (!f.exists()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Files.readAllLines(f.toPath(), StandardCharsets.UTF_8));
    }

    private File dataDir() {
        return new File(System.getProperty(DATA_DIR_PROPERTY, DEFAULT_DATA_DIR));
    }

    private <T extends Serializable> void saveList(String fileName, List<T> items) throws IOException {
        File dir = dataDir();
        dir.mkdirs();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(new File(dir, fileName)))) {
            oos.writeObject(new ArrayList<>(items));
        }
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> loadList(String fileName) throws IOException, ClassNotFoundException {
        File f = new File(dataDir(), fileName);
        if (!f.exists()) {
            return new ArrayList<>();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            return (List<T>) ois.readObject();
        }
    }
}
