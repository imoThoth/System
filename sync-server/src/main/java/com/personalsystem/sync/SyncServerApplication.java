package com.personalsystem.sync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** The sync server: stores records from your devices and hands them back. */
@SpringBootApplication
public class SyncServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(SyncServerApplication.class, args);
    }
}
