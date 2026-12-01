package io.recruitcrm.candidates;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CandidateManagerApplication {
    public static void main(String[] args) {
        SpringApplication.run(CandidateManagerApplication.class, args);
    }
}
