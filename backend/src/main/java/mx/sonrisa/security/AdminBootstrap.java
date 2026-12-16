package mx.sonrisa.security;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final JdbcTemplate db; private final Environment env; private final PasswordEncoder encoder;
    public AdminBootstrap(JdbcTemplate db,Environment env,PasswordEncoder encoder){this.db=db;this.env=env;this.encoder=encoder;}
    @Override public void run(ApplicationArguments args) {
        String username=env.getProperty("APP_ADMIN_USERNAME"), password=env.getProperty("APP_ADMIN_PASSWORD");
        if(username==null||password==null||password.length()<12)return;
        Integer count=db.queryForObject("SELECT count(*) FROM app_user WHERE username=?",Integer.class,username);
        if(count!=null&&count>0)return;
        String fullName=env.getProperty("APP_ADMIN_NAME","Administración del consultorio");
        Long userId=db.queryForObject("INSERT INTO app_user(username,password_hash,full_name) VALUES(?,?,?) RETURNING id",Long.class,username,encoder.encode(password),fullName);
        Long roleId=db.queryForObject("SELECT id FROM app_role WHERE name='ADMIN'",Long.class);
        db.update("INSERT INTO user_role(user_id,role_id) VALUES(?,?)",userId,roleId);
    }
}
