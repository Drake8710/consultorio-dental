package mx.sonrisa.user;

import jakarta.validation.Valid;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController @RequestMapping("/api/users")
public class UserController {
    public record RolePermissionsRequest(List<String> permissions){}
    private final JdbcTemplate db; private final PasswordEncoder passwords;
    public UserController(JdbcTemplate db,PasswordEncoder passwords){this.db=db;this.passwords=passwords;}
    @PreAuthorize("hasAuthority('users:read')") @GetMapping public List<Map<String,Object>> list(){return db.query("SELECT u.id,u.username,u.full_name,u.email,u.active,r.name role,coalesce(string_agg(DISTINCT p.module||':'||p.action,', '),'') permissions FROM app_user u LEFT JOIN user_role ur ON ur.user_id=u.id LEFT JOIN app_role r ON r.id=ur.role_id LEFT JOIN role_permission rp ON rp.role_id=r.id LEFT JOIN app_permission p ON p.id=rp.permission_id GROUP BY u.id,r.name ORDER BY u.full_name",(rs,n)->Map.of("id",rs.getLong("id"),"username",rs.getString("username"),"fullName",rs.getString("full_name"),"email",rs.getString("email") == null ? "" : rs.getString("email"),"active",rs.getBoolean("active"),"role",rs.getString("role") == null ? "" : rs.getString("role"),"permissions",rs.getString("permissions")));}
    @Transactional @PreAuthorize("hasAuthority('users:write')") @PostMapping public Map<String,Object> create(@Valid @RequestBody UserRequest body,Authentication auth){if(body.password()==null||body.password().length()<12)throw new IllegalArgumentException("La contraseña debe tener al menos 12 caracteres");Long roleId=db.queryForObject("SELECT id FROM app_role WHERE name=?",Long.class,body.role());assertRoleAssignmentAllowed(roleId,auth);Long id=db.queryForObject("INSERT INTO app_user(username,password_hash,full_name,email,active) VALUES(?,?,?,?,?) RETURNING id",Long.class,body.username(),passwords.encode(body.password()),body.fullName(),body.email(),body.active()==null||body.active());db.update("INSERT INTO user_role(user_id,role_id) VALUES(?,?)",id,roleId);return byId(id);}
    @Transactional @PreAuthorize("hasAuthority('users:write')") @PutMapping("/{id}") public Map<String,Object> update(@PathVariable long id,@Valid @RequestBody UserRequest body,Authentication auth){Long roleId=db.queryForObject("SELECT id FROM app_role WHERE name=?",Long.class,body.role());assertRoleAssignmentAllowed(roleId,auth);assertAccountChangeAllowed(id,roleId,body.active()==null||body.active(),auth);db.update("UPDATE app_user SET username=?,full_name=?,email=?,active=? WHERE id=?",body.username(),body.fullName(),body.email(),body.active()==null||body.active(),id);db.update("DELETE FROM user_role WHERE user_id=?",id);db.update("INSERT INTO user_role(user_id,role_id) VALUES(?,?)",id,roleId);if(body.password()!=null&&!body.password().isBlank()){if(body.password().length()<12)throw new IllegalArgumentException("La contraseña debe tener al menos 12 caracteres");db.update("UPDATE app_user SET password_hash=? WHERE id=?",passwords.encode(body.password()),id);db.update("DELETE FROM auth_session WHERE user_id=?",id);}return byId(id);}
    @Transactional @PreAuthorize("hasAuthority('users:delete')") @DeleteMapping("/{id}") public void deactivate(@PathVariable long id,Authentication auth){assertAccountChangeAllowed(id,null,false,auth);db.update("UPDATE app_user SET active=FALSE WHERE id=?",id);db.update("DELETE FROM auth_session WHERE user_id=?",id);}
    @PreAuthorize("hasAuthority('users:read')") @GetMapping("/roles") public List<Map<String,Object>> roles(){return db.query("SELECT r.id,r.name,coalesce(string_agg(p.module||':'||p.action,', ' ORDER BY p.module,p.action),'') permissions FROM app_role r LEFT JOIN role_permission rp ON rp.role_id=r.id LEFT JOIN app_permission p ON p.id=rp.permission_id GROUP BY r.id ORDER BY r.name",(rs,n)->Map.of("id",rs.getLong("id"),"name",rs.getString("name"),"permissions",rs.getString("permissions")));}
    @Transactional @PreAuthorize("hasAuthority('users:manage_roles')") @PutMapping("/roles/{roleId}/permissions") public Map<String,Object> permissions(@PathVariable long roleId,@RequestBody RolePermissionsRequest body,Authentication auth){String role=db.queryForObject("SELECT name FROM app_role WHERE id=?",String.class,roleId);if("ADMIN".equals(role))throw new IllegalArgumentException("Los permisos de administración no se pueden reducir desde esta pantalla");if(body==null)throw new IllegalArgumentException("Debes indicar los permisos del rol");List<String> requested=body.permissions()==null?List.of():body.permissions();for(String permission:requested){String[] parts=permission.split(":",2);if(parts.length!=2||db.queryForObject("SELECT count(*) FROM app_permission WHERE module=? AND action=?",Integer.class,parts[0],parts[1])==0)throw new IllegalArgumentException("Permiso desconocido: "+permission);if("users:manage_roles".equals(permission)&&!hasAuthority(auth,"users:manage_roles"))throw new AccessDeniedException("No tienes permiso para delegar la administración de roles");}db.update("DELETE FROM role_permission WHERE role_id=?",roleId);for(String permission:requested){String[] parts=permission.split(":",2);db.update("INSERT INTO role_permission(role_id,permission_id) SELECT ?,id FROM app_permission WHERE module=? AND action=? ON CONFLICT DO NOTHING",roleId,parts[0],parts[1]);}return db.queryForMap("SELECT r.id,r.name,coalesce(string_agg(p.module||':'||p.action,', ' ORDER BY p.module,p.action),'') permissions FROM app_role r LEFT JOIN role_permission rp ON rp.role_id=r.id LEFT JOIN app_permission p ON p.id=rp.permission_id WHERE r.id=? GROUP BY r.id",roleId);}
    private void assertRoleAssignmentAllowed(long roleId,Authentication auth) {
        Set<String> actorAuthorities=authoritiesOf(auth);
        List<String> targetAuthorities=db.query("SELECT p.module||':'||p.action FROM role_permission rp JOIN app_permission p ON p.id=rp.permission_id WHERE rp.role_id=?",(rs,row)->rs.getString(1),roleId);
        if(!actorAuthorities.containsAll(targetAuthorities))throw new AccessDeniedException("No puedes asignar una cuenta con permisos superiores a los tuyos");
    }
    private void assertAccountChangeAllowed(long userId,Long newRoleId,boolean remainsActive,Authentication auth) {
        String currentRole=db.queryForObject("SELECT r.name FROM user_role ur JOIN app_role r ON r.id=ur.role_id WHERE ur.user_id=?",String.class,userId);
        List<String> currentPermissions=db.query("SELECT p.module||':'||p.action FROM user_role ur JOIN role_permission rp ON rp.role_id=ur.role_id JOIN app_permission p ON p.id=rp.permission_id WHERE ur.user_id=?",(rs,row)->rs.getString(1),userId);
        if(!authoritiesOf(auth).containsAll(currentPermissions))throw new AccessDeniedException("No puedes modificar una cuenta con permisos superiores a los tuyos");
        if(!"ADMIN".equals(currentRole))return;
        if(!hasAuthority(auth,"users:manage_roles"))throw new AccessDeniedException("Solo administración puede modificar una cuenta administradora");
        boolean staysAdmin=remainsActive&&newRoleId!=null&&"ADMIN".equals(db.queryForObject("SELECT name FROM app_role WHERE id=?",String.class,newRoleId));
        if(!staysAdmin){Integer activeAdmins=db.queryForObject("SELECT count(*) FROM app_user u JOIN user_role ur ON ur.user_id=u.id JOIN app_role r ON r.id=ur.role_id WHERE u.active=TRUE AND r.name='ADMIN'",Integer.class);if(activeAdmins!=null&&activeAdmins<=1)throw new IllegalArgumentException("No se puede desactivar o degradar la última cuenta administradora");}
    }
    private Set<String> authoritiesOf(Authentication auth) {
        return auth==null?Set.of():auth.getAuthorities().stream().map(a->a.getAuthority()).collect(Collectors.toSet());
    }
    private boolean hasAuthority(Authentication auth,String authority){return auth!=null&&auth.getAuthorities().stream().anyMatch(a->authority.equals(a.getAuthority()));}
    private Map<String,Object> byId(long id){return db.queryForMap("SELECT u.id,u.username,u.full_name AS \"fullName\",u.email,u.active,r.name AS role FROM app_user u LEFT JOIN user_role ur ON ur.user_id=u.id LEFT JOIN app_role r ON r.id=ur.role_id WHERE u.id=?",id);}
}
