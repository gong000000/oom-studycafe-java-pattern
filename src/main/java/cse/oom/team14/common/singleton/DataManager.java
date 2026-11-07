package cse.oom.team14.common.singleton;

import cse.oom.team14.seat.model.Member;
import cse.oom.team14.seat.model.Seat;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public final class DataManager implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final String SEATS_FILE = "data/seats.dat";
    private static final String MEMBERS_FILE = "data/members.dat";
    private static final String ORDERS_FILE = "data/orders.dat";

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

    
    public synchronized void saveOrders(List<? extends Serializable> orders) throws IOException {
        writeObject(ORDERS_FILE, new ArrayList<>(orders));
    }

    @SuppressWarnings("unchecked")
    public synchronized List<? extends Serializable> loadOrders() throws IOException, ClassNotFoundException {
        Object obj = readObject(ORDERS_FILE);
        return obj == null ? new ArrayList<Serializable>() : (List<? extends Serializable>) obj;
    }

    private void writeObject(String path, Object data) throws IOException {
        new File("data").mkdirs();
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(path))) {
            oos.writeObject(data);
        }
    }

    private Object readObject(String path) throws IOException, ClassNotFoundException {
        File f = new File(path);
        if (!f.exists()) {
            return null;
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(path))) {
            return ois.readObject();
        }
    }
}
