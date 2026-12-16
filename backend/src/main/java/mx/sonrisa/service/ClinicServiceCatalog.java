package mx.sonrisa.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ClinicServiceCatalog {
    public record Item(long id,String code,String category,String name,String description,java.math.BigDecimal price,java.math.BigDecimal cost,int durationMinutes,boolean active) {}
    private final JdbcTemplate db;
    private final RowMapper<Item> mapper=(rs,n)->new Item(rs.getLong("id"),rs.getString("code"),rs.getString("category"),rs.getString("name"),rs.getString("description"),rs.getBigDecimal("price"),rs.getBigDecimal("cost"),rs.getInt("duration_minutes"),rs.getBoolean("active"));
    public ClinicServiceCatalog(JdbcTemplate db){this.db=db;}
    @Transactional(readOnly=true) public List<Item> list(String q,boolean includeInactive){String term="%"+(q==null?"":q.trim())+"%";return db.query("SELECT * FROM service WHERE (? OR active=TRUE) AND name ILIKE ? ORDER BY name",mapper,includeInactive,term);}
    @Transactional public Item create(ServiceRequest s){Long id=db.queryForObject("INSERT INTO service(name,code,category,description,price,cost,duration_minutes,active) VALUES(?,?,?,?,?,?,?,?) RETURNING id",Long.class,s.name(),s.code(),s.category()==null?"General":s.category(),s.description(),s.price(),s.cost()==null?java.math.BigDecimal.ZERO:s.cost(),s.durationMinutes()==null?30:s.durationMinutes(),s.active()==null||s.active());return get(id);}
    @Transactional(readOnly=true) public Item get(long id){return db.queryForObject("SELECT * FROM service WHERE id=?",mapper,id);}
    @Transactional public Item update(long id,ServiceRequest s){db.update("UPDATE service SET name=?,code=?,category=?,description=?,price=?,cost=?,duration_minutes=?,active=? WHERE id=?",s.name(),s.code(),s.category()==null?"General":s.category(),s.description(),s.price(),s.cost()==null?java.math.BigDecimal.ZERO:s.cost(),s.durationMinutes()==null?30:s.durationMinutes(),s.active()==null||s.active(),id);return get(id);}
    @Transactional public void deactivate(long id){db.update("UPDATE service SET active=FALSE WHERE id=?",id);}
}
