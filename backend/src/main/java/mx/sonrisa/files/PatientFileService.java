package mx.sonrisa.files;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PatientFileService {
    private static final Map<String,String> TYPES=Map.of("image/jpeg","jpg","image/png","png","application/pdf","pdf","application/dicom","dcm");
    private static final Set<String> FILE_TYPES=Set.of("RADIOGRAPH","PHOTO","CONSENT","OTHER");
    private final JdbcTemplate db; private final Path root;
    public PatientFileService(JdbcTemplate db,@Value("${app.files-dir:./private-files}")String dir){this.db=db;this.root=Path.of(dir).toAbsolutePath().normalize();}
    @Transactional public long save(long patientId,String fileType,MultipartFile file)throws IOException {
        String mime=file.getContentType()==null?"":file.getContentType().split(";",2)[0].trim().toLowerCase();String ext=TYPES.get(mime);if(ext==null)throw new IllegalArgumentException("Formato de archivo no permitido");if(file.isEmpty())throw new IllegalArgumentException("El archivo está vacío");if(file.getSize()>20L*1024*1024)throw new IllegalArgumentException("El archivo supera 20 MB");if(fileType==null||!FILE_TYPES.contains(fileType.toUpperCase()))throw new IllegalArgumentException("Tipo de archivo no permitido");
        byte[] content=file.getBytes();if(!mime.equals(detectMime(content)))throw new IllegalArgumentException("El contenido del archivo no coincide con su formato declarado");
        String key=UUID.randomUUID()+"."+ext;Path target=root.resolve(key).normalize();if(!target.startsWith(root))throw new IllegalArgumentException("Ruta no válida");Files.createDirectories(root);Files.write(target,content,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE);
        String rawName=file.getOriginalFilename()==null?"archivo":file.getOriginalFilename().replace('\\','/');String name=rawName.substring(rawName.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]", "").trim();if(name.isEmpty())name="archivo";if(name.length()>255)name=name.substring(0,255);
        try { Long id=db.queryForObject("INSERT INTO patient_file(patient_id,file_type,file_name,storage_key) VALUES(?,?,?,?) RETURNING id",Long.class,patientId,fileType.toUpperCase(),name,key);if("CONSENT".equalsIgnoreCase(fileType))db.update("INSERT INTO consent(patient_id,consent_type,signed_at,file_id) VALUES(?,?,now(),?)",patientId,"CONSENTIMIENTO INFORMADO",id);return id; }
        catch (RuntimeException ex) { try { Files.deleteIfExists(target); } catch (IOException cleanup) { ex.addSuppressed(cleanup); } throw ex; }
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> list(long patientId){return db.query("SELECT id,file_type,file_name,uploaded_at FROM patient_file WHERE patient_id=? ORDER BY uploaded_at DESC",(r,n)->Map.of("id",r.getLong("id"),"type",r.getString("file_type"),"name",r.getString("file_name"),"uploadedAt",r.getObject("uploaded_at",java.time.OffsetDateTime.class)),patientId);}
    @Transactional(readOnly=true) public Path path(long patientId,long fileId){String key=db.queryForObject("SELECT storage_key FROM patient_file WHERE patient_id=? AND id=?",String.class,patientId,fileId);Path p=root.resolve(key).normalize();if(!p.startsWith(root))throw new IllegalArgumentException("Ruta no válida");return p;}

    private String detectMime(byte[] bytes) {
        if(bytes.length>=3&&(bytes[0]&0xff)==0xff&&(bytes[1]&0xff)==0xd8&&(bytes[2]&0xff)==0xff)return "image/jpeg";
        byte[] png={(byte)0x89,0x50,0x4e,0x47,0x0d,0x0a,0x1a,0x0a};if(startsWith(bytes,png))return "image/png";
        if(startsWith(bytes,new byte[]{'%', 'P', 'D', 'F', '-'}))return "application/pdf";
        if(bytes.length>=132&&bytes[128]=='D'&&bytes[129]=='I'&&bytes[130]=='C'&&bytes[131]=='M')return "application/dicom";
        return "";
    }

    private boolean startsWith(byte[] value,byte[] prefix){if(value.length<prefix.length)return false;for(int i=0;i<prefix.length;i++)if(value[i]!=prefix[i])return false;return true;}
}
