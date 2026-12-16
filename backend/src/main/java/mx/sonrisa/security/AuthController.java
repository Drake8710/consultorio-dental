package mx.sonrisa.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController @RequestMapping("/api/auth")
public class AuthController {
    public record LoginRequest(@NotBlank String username,@NotBlank String password) {}
    private final JdbcTemplate db; private final PasswordEncoder passwords; private final TokenService tokens;
    public AuthController(JdbcTemplate db,PasswordEncoder passwords,TokenService tokens){this.db=db;this.passwords=passwords;this.tokens=tokens;}
    @PostMapping("/login") public Map<String,Object> login(@Valid @RequestBody LoginRequest body) {
        var rows=db.query("SELECT u.id,u.username,u.full_name,u.password_hash,r.name role FROM app_user u JOIN user_role ur ON ur.user_id=u.id JOIN app_role r ON r.id=ur.role_id WHERE u.username=? AND u.active=TRUE",(rs,n)->new Object[]{rs.getLong("id"),rs.getString("username"),rs.getString("full_name"),rs.getString("password_hash"),rs.getString("role")},body.username());
        if(rows.isEmpty()||!passwords.matches(body.password(),(String)rows.get(0)[3])) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Usuario o contraseña incorrectos");
        Object[] user=rows.get(0);return Map.of("token",tokens.issue((Long)user[0]),"username",user[1],"fullName",user[2],"role",user[4]);
    }
    @GetMapping("/me") public Map<String,Object> me(@AuthenticationPrincipal TokenService.Identity identity){return Map.of("username",identity.username(),"fullName",identity.fullName(),"role",identity.role(),"permissions",identity.authorities().stream().map(a->a.getAuthority()).toList());}
    @PostMapping("/logout") public void logout(@RequestHeader("Authorization") String authorization){if(authorization.startsWith("Bearer "))tokens.revoke(authorization.substring(7));}
}
