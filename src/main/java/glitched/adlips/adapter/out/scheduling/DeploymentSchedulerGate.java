package glitched.adlips.adapter.out.scheduling;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DeploymentSchedulerGate {
    private static final int LOCK_NAMESPACE = 1022001;
    private final String activeSlotFile;
    private final String localSlot;
    private final JdbcTemplate jdbc;

    public DeploymentSchedulerGate(
            @Value("${app.scheduling.active-slot-file:}") String activeSlotFile,
            @Value("${app.scheduling.slot:}") String localSlot,
            JdbcTemplate jdbc) {
        this.activeSlotFile = activeSlotFile;
        this.localSlot = localSlot;
        this.jdbc = jdbc;
    }

    public void run(int task, Runnable action) {
        if (activeSlotFile.isBlank()) {
            action.run();
            return;
        }

        if (!isActiveSlot()) return;
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            try (var lock = connection.prepareStatement("SELECT pg_try_advisory_lock(?, ?)")) {
                lock.setInt(1, LOCK_NAMESPACE);
                lock.setInt(2, task);
                try (var result = lock.executeQuery()) {
                    if (!result.next() || !result.getBoolean(1)) return null;
                }
            }
            try {
                if (isActiveSlot()) action.run();
            } finally {
                try (var unlock = connection.prepareStatement("SELECT pg_advisory_unlock(?, ?)")) {
                    unlock.setInt(1, LOCK_NAMESPACE);
                    unlock.setInt(2, task);
                    unlock.execute();
                }
            }
            return null;
        });
    }

    private boolean isActiveSlot() {
        try {
            return Files.readString(Path.of(activeSlotFile)).strip().equals(localSlot);
        } catch (NoSuchFileException absent) {
            return false;
        } catch (IOException error) {
            throw new IllegalStateException("Cannot read active scheduling slot", error);
        }
    }
}
