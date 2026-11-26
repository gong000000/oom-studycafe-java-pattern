package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.pass.PassUsage;
import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.Refund;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import cse.oom.team14.seat.model.Seat;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.io.Writer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.WRITE;

/** 세대별 운영 스냅샷을 원자적으로 저장하고 복원한다. */
public class FileDataStore implements DataStore {
    private static final Logger LOG = Logger.getLogger(FileDataStore.class.getName());
    private static final String SEATS_FILE = "seats.dat";
    private static final String MEMBERS_FILE = "members.dat";
    private static final String ORDERS_FILE = "orders.dat";
    private static final String RESERVATIONS_FILE = "reservations.dat";
    private static final String NOTIFICATIONS_FILE = "notifications.dat";
    private static final String CLEARED_NOTIFICATIONS_FILE = "cleared-notifications.dat";
    private static final String STOCK_FILE = "stock.dat";
    private static final String PAYMENTS_FILE = "payments.dat";
    private static final String REFUNDS_FILE = "refunds.dat";
    private static final String PERIOD_PASSES_FILE = "period-passes.dat";
    private static final String PASS_USAGES_FILE = "pass-usages.dat";
    private static final String RESERVATION_HISTORY_FILE = "reservation-history.dat";
    private static final String COMMAND_LOG_FILE = "command.log";
    private static final String SNAPSHOT_LOCK_FILE = ".operational.lock";
    private static final String GENERATION_PREFIX = "generation-";
    private static final List<String> SNAPSHOT_FILES = List.of(
            SEATS_FILE, MEMBERS_FILE, ORDERS_FILE, RESERVATIONS_FILE, NOTIFICATIONS_FILE,
            STOCK_FILE, CLEARED_NOTIFICATIONS_FILE, PAYMENTS_FILE, REFUNDS_FILE,
            PERIOD_PASSES_FILE, PASS_USAGES_FILE, RESERVATION_HISTORY_FILE);

    private final Path dataDir;
    private final Object lock;

    FileDataStore(Path dataDir) {
        this(dataDir, new Object());
    }

    FileDataStore(Path dataDir, Object lock) {
        if (dataDir == null) throw new IllegalArgumentException("dataDir must not be null");
        if (lock == null) throw new IllegalArgumentException("lock must not be null");
        this.dataDir = dataDir.toAbsolutePath().normalize();
        this.lock = lock;
    }

    public Path dataDir() {
        return dataDir;
    }

    @Override public List<Seat> loadSeats() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadLegacyList(SEATS_FILE, Seat.class); }
    }

    @Override public List<Member> loadMembers() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadLegacyList(MEMBERS_FILE, Member.class); }
    }

    @Override public List<Order> loadOrders() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadLegacyList(ORDERS_FILE, Order.class); }
    }

    @Override public List<Reservation> loadReservations() throws IOException, ClassNotFoundException {
        synchronized (lock) { return loadLegacyList(RESERVATIONS_FILE, Reservation.class); }
    }

    @Override
/** 가장 최신 세대의 운영 스냅샷을 읽는다. */
    public Optional<OperationalSnapshot> loadOperationalSnapshot() throws IOException {
        if (Files.notExists(dataDir)) {
            return Optional.empty();
        }
        return withFileLock(() -> {
            List<Generation> generations = generations();
            return generations.isEmpty() ? Optional.empty() : Optional.of(readSnapshot(generations.getFirst()));
        });
    }

    @Override
/** 임시 디렉터리에 스냅샷을 쓴 뒤 원자적으로 세대 디렉터리로 교체한다. */
    public void saveOperationalSnapshot(OperationalSnapshot snapshot, long expectedRevision) throws IOException {
        if (snapshot == null || expectedRevision < 0 || snapshot.revision() - 1 != expectedRevision) {
            throw new IllegalArgumentException("이전 저장본과 다음 저장본 번호가 이어져야 합니다.");
        }
        withFileLock(() -> {
            List<Generation> generations = generations();
            long latestRevision = generations.isEmpty() ? 0 : generations.getFirst().revision();
            if (expectedRevision != latestRevision) {
                throw new StaleRevisionException();
            }
            if (!generations.isEmpty()) {
                readSnapshot(generations.getFirst());
            }
            Path staging = Files.createTempDirectory(dataDir, ".pending-");
            try {
                writeObject(staging.resolve(SEATS_FILE), new ArrayList<>(snapshot.seats()));
                writeObject(staging.resolve(MEMBERS_FILE), new ArrayList<>(snapshot.members()));
                writeObject(staging.resolve(ORDERS_FILE), new ArrayList<>(snapshot.orders()));
                writeObject(staging.resolve(RESERVATIONS_FILE), new ArrayList<>(snapshot.reservations()));
                writeObject(staging.resolve(NOTIFICATIONS_FILE), new ArrayList<>(snapshot.notifications()));
                writeObject(staging.resolve(CLEARED_NOTIFICATIONS_FILE),
                        new ArrayList<>(snapshot.clearedNotificationIds()));
                writeObject(staging.resolve(STOCK_FILE), new HashMap<>(snapshot.stock()));
                writeObject(staging.resolve(PAYMENTS_FILE), new ArrayList<>(snapshot.payments()));
                writeObject(staging.resolve(REFUNDS_FILE), new ArrayList<>(snapshot.refunds()));
                writeObject(staging.resolve(PERIOD_PASSES_FILE), new ArrayList<>(snapshot.periodPasses()));
                writeObject(staging.resolve(PASS_USAGES_FILE), new ArrayList<>(snapshot.passUsages()));
                writeObject(staging.resolve(RESERVATION_HISTORY_FILE),
                        new ArrayList<>(snapshot.reservationHistory()));
                Files.move(staging, dataDir.resolve(GENERATION_PREFIX + snapshot.revision()), ATOMIC_MOVE);
            } catch (IOException | RuntimeException e) {
                removeGeneration(staging);
                throw e;
            }
            for (int i = 1; i < generations.size(); i++) {
                removeGeneration(generations.get(i).directory());
            }
            return null;
        });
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

    private static void writeObject(Path file, Serializable value) throws IOException {
        try (var stream = new FileOutputStream(file.toFile());
                var out = new ObjectOutputStream(stream)) {
            out.writeObject(value);
            out.flush();
            stream.getChannel().force(true);
        }
    }

    private <T> List<T> loadLegacyList(String fileName, Class<T> type) throws IOException, ClassNotFoundException {
        Path file = dataDir.resolve(fileName);
        try {
            if (Files.size(file) == 0) {
                return new ArrayList<>();
            }
        } catch (NoSuchFileException absent) {
            return new ArrayList<>();
        }
        return readList(file, type);
    }

    private static <T> List<T> readOptionalList(Path file, Class<T> type) throws IOException, ClassNotFoundException {
        return Files.notExists(file) ? List.of() : readList(file, type);
    }

    private static <T> List<T> readList(Path file, Class<T> type) throws IOException, ClassNotFoundException {
        if (!(readObject(file) instanceof List<?> stored)) {
            throw invalidData(file);
        }
        List<T> values = new ArrayList<>(stored.size());
        for (Object value : stored) {
            if (!type.isInstance(value)) {
                throw invalidData(file);
            }
            values.add(type.cast(value));
        }
        return values;
    }

    private static Map<Drink, Integer> readStock(Path file) throws IOException, ClassNotFoundException {
        if (!(readObject(file) instanceof Map<?, ?> stored)) {
            throw invalidData(file);
        }
        Map<Drink, Integer> stock = new EnumMap<>(Drink.class);
        for (var entry : stored.entrySet()) {
            if (!(entry.getKey() instanceof Drink drink) || !(entry.getValue() instanceof Integer quantity)
                    || quantity < 0) {
                throw invalidData(file);
            }
            stock.put(drink, quantity);
        }
        return stock;
    }

    private static Object readObject(Path file) throws IOException, ClassNotFoundException {
        if (!Files.isRegularFile(file, NOFOLLOW_LINKS)) {
            throw invalidData(file);
        }
        try (var in = new ObjectInputStream(Files.newInputStream(file))) {
            return in.readObject();
        }
    }

    private static IOException invalidData(Path file) {
        return new IOException("저장 파일을 복원할 수 없습니다: " + file);
    }

/** 세대 디렉터리의 파일을 검증하며 OperationalSnapshot으로 복원한다. */
    private static OperationalSnapshot readSnapshot(Generation generation) throws IOException {
        Path directory = generation.directory();
        try {
            Path clearedNotifications = directory.resolve(CLEARED_NOTIFICATIONS_FILE);
            return new OperationalSnapshot(generation.revision(),
                    readList(directory.resolve(SEATS_FILE), Seat.class),
                    readList(directory.resolve(MEMBERS_FILE), Member.class),
                    readList(directory.resolve(ORDERS_FILE), Order.class),
                    readList(directory.resolve(RESERVATIONS_FILE), Reservation.class),
                    readList(directory.resolve(NOTIFICATIONS_FILE), Notification.class),
                    readStock(directory.resolve(STOCK_FILE)),
                    Files.notExists(clearedNotifications) ? Set.of() : Set.copyOf(readList(clearedNotifications, String.class)),
                    readOptionalList(directory.resolve(PAYMENTS_FILE), Payment.class),
                    readOptionalList(directory.resolve(REFUNDS_FILE), Refund.class),
                    readOptionalList(directory.resolve(PERIOD_PASSES_FILE), PeriodPass.class),
                    readOptionalList(directory.resolve(PASS_USAGES_FILE), PassUsage.class),
                    readOptionalList(directory.resolve(RESERVATION_HISTORY_FILE), ReservationHistoryEntry.class));
        } catch (ClassNotFoundException | RuntimeException e) {
            throw new IOException("운영 저장본을 복원할 수 없습니다: " + directory, e);
        }
    }

    private List<Generation> generations() throws IOException {
        List<Generation> generations = new ArrayList<>();
        try (var paths = Files.newDirectoryStream(dataDir, GENERATION_PREFIX + "*")) {
            for (Path path : paths) {
                String name = path.getFileName().toString();
                long revision;
                try {
                    revision = Long.parseLong(name.substring(GENERATION_PREFIX.length()));
                } catch (NumberFormatException e) {
                    throw invalidData(path);
                }
                if (revision < 1 || !name.equals(GENERATION_PREFIX + revision)
                        || !Files.isDirectory(path, NOFOLLOW_LINKS)) {
                    throw invalidData(path);
                }
                generations.add(new Generation(revision, path));
            }
        }
        generations.sort(Comparator.comparingLong(Generation::revision).reversed());
        return generations;
    }

    private static void removeGeneration(Path directory) {
        try {
            for (String fileName : SNAPSHOT_FILES) {
                Files.deleteIfExists(directory.resolve(fileName));
            }
            Files.deleteIfExists(directory);
        } catch (IOException | SecurityException e) {
            LOG.log(Level.WARNING, "임시 또는 이전 저장본 정리 실패", e);
        }
    }

    private <T> T withFileLock(FileOperation<T> operation) throws IOException {
        synchronized (lock) {
            Files.createDirectories(dataDir);
            T result = null;
            boolean completed = false;
            try (FileChannel channel = FileChannel.open(dataDir.resolve(SNAPSHOT_LOCK_FILE), CREATE, WRITE);
                    FileLock fileLock = channel.tryLock()) {
                if (fileLock == null) {
                    throw new IOException("다른 실행에서 데이터를 저장 중입니다. 다시 시도해 주세요.");
                }
                result = operation.run();
                completed = true;
            } catch (OverlappingFileLockException e) {
                throw new IOException("데이터 파일 사용 중입니다. 다시 시도해 주세요.", e);
            } catch (IOException e) {
                if (!completed) {
                    throw e;
                }
                LOG.log(Level.WARNING, "데이터 파일 잠금 해제 실패", e);
            }
            return result;
        }
    }

    private record Generation(long revision, Path directory) { }

    @FunctionalInterface
    private interface FileOperation<T> {
        T run() throws IOException;
    }
}
