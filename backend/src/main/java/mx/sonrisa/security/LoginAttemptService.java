package mx.sonrisa.security;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class LoginAttemptService {
    private static final int MAX_ACCOUNT_FAILURES = 10;
    private static final int MAX_ADDRESS_FAILURES = 50;
    private final JdbcTemplate db;

    public LoginAttemptService(JdbcTemplate db) {
        this.db = db;
    }

    public void assertAllowed(String remoteAddress, String username) {
        String ipKey = key("ip:" + remoteAddress);
        String userKey = key("user:" + username.toLowerCase(Locale.ROOT));
        Integer blocked = db.queryForObject("SELECT count(*) FROM auth_login_attempt WHERE window_started_at>now()-interval '15 minutes'"
                + " AND ((key_hash=? AND failure_count>=?) OR (key_hash=? AND failure_count>=?))",
                Integer.class, ipKey, MAX_ADDRESS_FAILURES, userKey, MAX_ACCOUNT_FAILURES);
        if (blocked != null && blocked > 0) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos. Espera 15 minutos.");
        }
    }

    @Transactional
    public void failed(String remoteAddress, String username) {
        db.update("DELETE FROM auth_login_attempt WHERE window_started_at<=now()-interval '15 minutes'");
        increment(key("ip:" + remoteAddress));
        increment(key("user:" + username.toLowerCase(Locale.ROOT)));
    }

    @Transactional
    public void succeeded(String username) {
        db.update("DELETE FROM auth_login_attempt WHERE key_hash=?", key("user:" + username.toLowerCase(Locale.ROOT)));
    }

    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void removeExpiredAttempts() {
        db.update("DELETE FROM auth_login_attempt WHERE window_started_at<=now()-interval '15 minutes'");
    }

    private void increment(String key) {
        db.update("INSERT INTO auth_login_attempt(key_hash,failure_count,window_started_at) VALUES(?,1,now())"
                + " ON CONFLICT(key_hash) DO UPDATE SET"
                + " failure_count=CASE WHEN auth_login_attempt.window_started_at<=now()-interval '15 minutes' THEN 1 ELSE auth_login_attempt.failure_count+1 END,"
                + " window_started_at=CASE WHEN auth_login_attempt.window_started_at<=now()-interval '15 minutes' THEN now() ELSE auth_login_attempt.window_started_at END", key);
    }

    private String key(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
