package mx.sonrisa.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
public class TokenService {
    public record Identity(long id, String username, String fullName, String role, List<SimpleGrantedAuthority> authorities) {}
    private final JdbcTemplate db;
    private final SecureRandom random = new SecureRandom();
    public TokenService(JdbcTemplate db) { this.db=db; }
    @Transactional public String issue(long userId) {
        byte[] bytes=new byte[32]; random.nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        // Keep the interval arithmetic in PostgreSQL. JdbcTemplate cannot infer a JDBC
        // type for java.time.Duration, so binding Duration as the third parameter fails.
        db.update("INSERT INTO auth_session(token_hash,user_id,expires_at) VALUES(?,?,now()+interval '12 hours')", hash(token), userId);
        return token;
    }
    @Transactional(readOnly=true) public Identity resolve(String token) {
        List<Identity> matches=db.query("SELECT u.id,u.username,u.full_name,r.name role FROM auth_session s JOIN app_user u ON u.id=s.user_id JOIN user_role ur ON ur.user_id=u.id JOIN app_role r ON r.id=ur.role_id WHERE s.token_hash=? AND s.expires_at>now() AND u.active=TRUE", (rs,n)->{
            long id=rs.getLong("id");
            List<SimpleGrantedAuthority> authorities=db.query("SELECT p.module,p.action FROM role_permission rp JOIN app_permission p ON p.id=rp.permission_id JOIN user_role ur ON ur.role_id=rp.role_id WHERE ur.user_id=?", (row,i)->new SimpleGrantedAuthority(row.getString("module")+":"+row.getString("action")), id);
            authorities.add(new SimpleGrantedAuthority("ROLE_"+rs.getString("role")));
            return new Identity(id,rs.getString("username"),rs.getString("full_name"),rs.getString("role"),authorities);
        },hash(token));
        return matches.isEmpty()?null:matches.get(0);
    }
    @Transactional public void revoke(String token) { db.update("DELETE FROM auth_session WHERE token_hash=?",hash(token)); }
    private String hash(String value) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); } catch(Exception e) { throw new IllegalStateException(e); } }
}
