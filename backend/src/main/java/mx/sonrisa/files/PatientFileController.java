package mx.sonrisa.files;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/patients/{patientId}/files")
public class PatientFileController {
    private final PatientFileService service;
    public PatientFileController(PatientFileService service){this.service=service;}
    @PreAuthorize("hasAuthority('clinical:read')") @GetMapping public List<Map<String,Object>> list(@PathVariable long patientId){return service.list(patientId);}
    @PreAuthorize("hasAuthority('clinical:write')") @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public Map<String,Long> upload(@PathVariable long patientId,@RequestParam String type,@RequestParam MultipartFile file)throws IOException{return Map.of("id",service.save(patientId,type,file));}
    @PreAuthorize("hasAuthority('clinical:read')") @GetMapping("/{fileId}") public ResponseEntity<FileSystemResource> get(@PathVariable long patientId,@PathVariable long fileId)throws IOException{var path=service.path(patientId,fileId);var resource=new FileSystemResource(path);return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+path.getFileName()+"\"").header(HttpHeaders.CACHE_CONTROL,"no-store").header("X-Content-Type-Options","nosniff").contentType(MediaType.APPLICATION_OCTET_STREAM).body(resource);}
}
