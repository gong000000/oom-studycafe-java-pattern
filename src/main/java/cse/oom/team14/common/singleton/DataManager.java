package cse.oom.team14.common.singleton;

import cse.oom.team14.order.model.Order;
import cse.oom.team14.seat.model.Member;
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

public final class DataManager implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String DATA_DIR_PROPERTY = "studycafe.data.dir";
    private static final String DEFAULT_DATA_DIR = "data";
    private static final String SEATS_FILE = "seats.dat";
    private static final String MEMBERS_FILE = "members.dat";
    private static final String ORDERS_FILE = "orders.dat";
    private static final String COMMAND_LOG_FILE = "command.log";

    private DataManager() {
    }

    private static class Holder {
        static final DataManager INSTANCE = new DataManager();
    }

    public static DataManager getInstance() {
        return Holder.INSTANCE;
    }

    private Object readResolve() {
        return getInstance();
    }

    public synchronized void saveSeats(List<Seat> seats) throws IOException {
        writeObject(SEATS_FILE, new ArrayList<>(seats));
    }

    @SuppressWarnings("unchecked")
    public synchronized List<Seat> loadSeats() throws IOException, ClassNotFoundException {
        Object obj = readObject(SEATS_FILE);
        return obj == null ? new ArrayList<>() : (List<Seat>) obj;
    }

    public synchronized void saveMembers(List<Member> members) throws IOException {
        writeObject(MEMBERS_FILE, new ArrayList<>(members));
    }

    @SuppressWarnings("unchecked")
    public synchronized List<Member> loadMembers() throws IOException, ClassNotFoundException {
        Object obj = readObject(MEMBERS_FILE);
        return obj == null ? new ArrayList<>() : (List<Member>) obj;
    }

    public synchronized void saveOrders(List<Order> orders) throws IOException {
        writeObject(ORDERS_FILE, new ArrayList<>(orders));
    }

    @SuppressWarnings("unchecked")
    public synchronized List<Order> loadOrders() throws IOException, ClassNotFoundException {
        Object obj = readObject(ORDERS_FILE);
        return obj == null ? new ArrayList<>() : (List<Order>) obj;
    }

    
    public synchronized void appendCommandLog(String line) throws IOException {
        File dir = dataDir();
        dir.mkdirs();
        try (Writer w = new OutputStreamWriter(
                new FileOutputStream(new File(dir, COMMAND_LOG_FILE), true), StandardCharsets.UTF_8)) {
            w.write(LocalDateTime.now() + " | " + line + System.lineSeparator());
        }
    }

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

    private void writeObject(String fileName, Object data) throws IOException {
        File dir = dataDir();
        dir.mkdirs();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(new File(dir, fileName)))) {
            oos.writeObject(data);
        }
    }

    private Object readObject(String fileName) throws IOException, ClassNotFoundException {
        File f = new File(dataDir(), fileName);
        if (!f.exists()) {
            return null;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            return ois.readObject();
        }
    }
}
