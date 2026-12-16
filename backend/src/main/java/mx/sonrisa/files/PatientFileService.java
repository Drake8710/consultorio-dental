package mx.sonrisa.files;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PatientFileService {
    private static final Map<String,String> TYPES=Map.of("image/jpeg","jpg","image/png","png","application/pdf","pdf","application/dicom","dcm");
    private final JdbcTemplate db; private final Path root;
    public PatientFileService(JdbcTemplate db,@Value("${app.files-dir:./private-files}")String dir){this.db=db;this.root=Path.of(dir).toAbsolutePath().normalize();}
    @Transactional public long save(long patientId,String fileType,MultipartFile file)throws IOException {
        String mime=file.getContentType()==null?"":file.getContentType().toLowerCase();String ext=TYPES.get(mime);if(ext==null)throw new IllegalArgumentException("Formato de archivo no permitido");if(file.isEmpty())throw new IllegalArgumentException("El archivo está vacío");if(file.getSize()>20L*1024*1024)throw new IllegalArgumentException("El archivo supera 20 MB");
        String key=UUID.randomUUID()+"."+ext;Path target=root.resolve(key).normalize();if(!target.startsWith(root))throw new IllegalArgumentException("Ruta no válida");Files.createDirectories(root);file.getInputStream().transferTo(Files.newOutputStream(target));
        String name=Path.of(file.getOriginalFilename()==null?"archivo":file.getOriginalFilename()).getFileName().toString();Long id=db.queryForObject("INSERT INTO patient_file(patient_id,file_type,file_name,storage_key) VALUES(?,?,?,?) RETURNING id",Long.class,patientId,fileType,name,key);if("CONSENT".equalsIgnoreCase(fileType))db.update("INSERT INTO consent(patient_id,consent_type,signed_at,file_id) VALUES(?,?,now(),?)",patientId,"CONSENTIMIENTO INFORMADO",id);return id;
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> list(long patientId){return db.query("SELECT id,file_type,file_name,uploaded_at FROM patient_file WHERE patient_id=? ORDER BY uploaded_at DESC",(r,n)->Map.of("id",r.getLong("id"),"type",r.getString("file_type"),"name",r.getString("file_name"),"uploadedAt",r.getObject("uploaded_at",java.time.OffsetDateTime.class)),patientId);}
    @Transactional(readOnly=true) public Path path(long patientId,long fileId){String key=db.queryForObject("SELECT storage_key FROM patient_file WHERE patient_id=? AND id=?",String.class,patientId,fileId);Path p=root.resolve(key).normalize();if(!p.startsWith(root))throw new IllegalArgumentException("Ruta no válida");return p;}
}
