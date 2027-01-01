package com.sms;

import com.sms.cli.ConsoleUI;
import com.sms.exception.StorageException;
import com.sms.repository.CsvStudentRepository;
import com.sms.repository.InMemoryStudentRepository;
import com.sms.repository.StudentRepository;
import com.sms.service.StudentService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Application entry point for the Student Management System CLI.
 */
public final class Main {

    private static final Path DEFAULT_DATA_PATH = Path.of("data", "students.csv");

    private Main() {
    }

    public static void main(String[] args) {
        Path dataPath = DEFAULT_DATA_PATH;
        boolean inMemory = false;
        boolean seedIfEmpty = true;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help", "-h" -> {
                    printUsage();
                    return;
                }
                case "--in-memory" -> inMemory = true;
                case "--empty" -> seedIfEmpty = false;
                case "--data" -> {
                    if (i + 1 >= args.length) {
                        System.err.println("[Error] Missing file path after --data.");
                        printUsage();
                        System.exit(1);
                    }
                    dataPath = Path.of(args[++i]);
                }
                default -> {
                    System.err.println("[Error] Unknown argument: " + args[i]);
                    printUsage();
                    System.exit(1);
                }
            }
        }

        StudentRepository repository = inMemory
                ? new InMemoryStudentRepository()
                : new CsvStudentRepository(dataPath);

        StudentService service;
        try {
            service = new StudentService(repository);
            if (seedIfEmpty && service.getStudentCount() == 0) {
                int seeded = service.seedSampleDataIfEmpty();
                System.out.println("Initialized " + seeded + " sample student records.");
            }
        } catch (StorageException ex) {
            System.err.println("[Error] Could not initialize storage: " + ex.getMessage());
            System.exit(1);
            return;
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        ConsoleUI ui = new ConsoleUI(service, reader, System.out);
        ui.run();
    }

    private static void printUsage() {
        System.out.println("Usage: java -cp out com.sms.Main [options]");
        System.out.println("Options:");
        System.out.println("  --data <path>   Path to CSV storage file (default: data/students.csv)");
        System.out.println("  --in-memory     Run without reading or writing files");
        System.out.println("  --empty         Start with an empty roster instead of seeding sample students");
        System.out.println("  -h, --help      Show this help message");
    }
}
