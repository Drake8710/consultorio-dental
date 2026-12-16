package mx.sonrisa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ConsultorioApplication {
    public static void main(String[] args) { SpringApplication.run(ConsultorioApplication.class, args); }
}
