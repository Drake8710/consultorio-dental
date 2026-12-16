package mx.sonrisa.quote;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class QuoteService {
    public record Item(Long id,Long serviceId,String description,BigDecimal quantity,BigDecimal unitPrice,BigDecimal total) {}
    public record Quote(long id,long patientId,String patientName,String status,java.time.LocalDate validUntil,String notes,BigDecimal discount,BigDecimal subtotal,BigDecimal total,java.time.OffsetDateTime createdAt,List<Item> items) {}
    private final JdbcTemplate db;
    public QuoteService(JdbcTemplate db){this.db=db;}
    @Transactional(readOnly=true) public List<Quote> list(String q){String term="%"+(q==null?"":q.trim())+"%";List<Long> ids=db.query("SELECT q.id FROM quote q JOIN patient p ON p.id=q.patient_id WHERE cast(q.id as text) ILIKE ? OR p.first_name ILIKE ? OR p.last_name ILIKE ? ORDER BY q.created_at DESC",(r,n)->r.getLong(1),term,term,term);return ids.stream().map(this::get).toList();}
    @Transactional(readOnly=true) public Quote get(long id){var rows=db.query("SELECT q.*,concat(p.first_name,' ',p.last_name) patient_name FROM quote q JOIN patient p ON p.id=q.patient_id WHERE q.id=?",(r,n)->new Object[]{r.getLong("id"),r.getLong("patient_id"),r.getString("patient_name"),r.getString("status"),r.getDate("valid_until")==null?null:r.getDate("valid_until").toLocalDate(),r.getString("notes"),r.getBigDecimal("discount"),r.getObject("created_at",java.time.OffsetDateTime.class)},id);if(rows.isEmpty())throw new org.springframework.dao.EmptyResultDataAccessException(1);Object[] q=rows.get(0);List<Item> items=db.query("SELECT qi.id,qi.service_id,qi.description,qi.quantity,qi.unit_price FROM quote_item qi WHERE qi.quote_id=? ORDER BY qi.id",(r,n)->{BigDecimal quantity=r.getBigDecimal("quantity"),price=r.getBigDecimal("unit_price");return new Item(r.getLong("id"),r.getObject("service_id",Long.class),r.getString("description"),quantity,price,quantity.multiply(price));},id);BigDecimal subtotal=items.stream().map(Item::total).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal discount=(BigDecimal)q[6];return new Quote((long)q[0],(long)q[1],(String)q[2],(String)q[3],(java.time.LocalDate)q[4],(String)q[5],discount,subtotal,subtotal.subtract(discount).max(BigDecimal.ZERO),(java.time.OffsetDateTime)q[7],items);}
    @Transactional public Quote create(QuoteRequest body,Authentication authentication){long userId=authentication.getPrincipal() instanceof mx.sonrisa.security.TokenService.Identity i?i.id():0;Long id=db.queryForObject("INSERT INTO quote(patient_id,created_by,valid_until,notes,discount,status) VALUES(?,?,?,?,?,'DRAFT') RETURNING id",Long.class,body.patientId(),userId==0?null:userId,body.validUntil(),body.notes(),body.discount()==null?BigDecimal.ZERO:body.discount());insertItems(id,body.items());return get(id);}
    @Transactional public Quote update(long id,QuoteRequest body){db.update("UPDATE quote SET patient_id=?,valid_until=?,notes=?,discount=? WHERE id=? AND status='DRAFT'",body.patientId(),body.validUntil(),body.notes(),body.discount()==null?BigDecimal.ZERO:body.discount(),id);db.update("DELETE FROM quote_item WHERE quote_id=?",id);insertItems(id,body.items());return get(id);}
    @Transactional public Quote status(long id,String status){if(!List.of("DRAFT","SENT","APPROVED","REJECTED","EXPIRED").contains(status))throw new IllegalArgumentException("Estado de presupuesto no válido");db.update("UPDATE quote SET status=? WHERE id=?",status,id);return get(id);}
    @Transactional public void delete(long id){db.update("DELETE FROM quote WHERE id=? AND status='DRAFT'",id);}
    private void insertItems(long quoteId,List<QuoteRequest.Item> items){if(items==null)return;for(var item:items){String description=item.description();BigDecimal price=item.unitPrice();if(item.serviceId()!=null){var row=db.queryForMap("SELECT name,price FROM service WHERE id=?",item.serviceId());if(description==null||description.isBlank())description=(String)row.get("name");if(price==null)price=(BigDecimal)row.get("price");}if(description==null||description.isBlank()||price==null)throw new IllegalArgumentException("Cada partida debe incluir servicio o descripción y precio");db.update("INSERT INTO quote_item(quote_id,service_id,description,quantity,unit_price) VALUES(?,?,?,?,?)",quoteId,item.serviceId(),description,item.quantity(),price);}}
}
