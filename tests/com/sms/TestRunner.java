package com.sms;

import com.sms.cli.ConsoleUITest;
import com.sms.model.StudentModelTest;
import com.sms.repository.CsvStudentRepositoryTest;
import com.sms.service.StudentServiceTest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Lightweight test runner executing all unit and CLI test suites without external dependencies.
 */
public final class TestRunner {

    private static final List<Class<?>> SUITES = List.of(
            StudentModelTest.class,
            StudentServiceTest.class,
            CsvStudentRepositoryTest.class,
            ConsoleUITest.class
    );

    private TestRunner() {
    }

    public static void main(String[] args) {
        int totalPassed = 0;
        int totalFailed = 0;
        long startNanos = System.nanoTime();

        for (Class<?> suiteClass : SUITES) {
            System.out.println("\n=== " + suiteClass.getSimpleName() + " ===");
            List<Method> testMethods = Arrays.stream(suiteClass.getDeclaredMethods())
                    .filter(m -> m.getName().startsWith("test") && m.getParameterCount() == 0)
                    .sorted(Comparator.comparing(Method::getName))
                    .toList();

            for (Method method : testMethods) {
                try {
                    Object instance = suiteClass.getDeclaredConstructor().newInstance();
                    method.invoke(instance);
                    totalPassed++;
                    System.out.println("  [PASS] " + method.getName());
                } catch (InvocationTargetException ex) {
                    totalFailed++;
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    System.out.println("  [FAIL] " + method.getName() + " -> " + cause.getMessage());
                } catch (ReflectiveOperationException ex) {
                    totalFailed++;
                    System.out.println("  [FAIL] " + method.getName() + " -> Runner error: " + ex.getMessage());
                }
            }
        }

        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
        System.out.println("\n------------------------------------------------------------");
        System.out.printf("Test Summary: %d passed, %d failed, %d total (%d ms)%n",
                totalPassed, totalFailed, totalPassed + totalFailed, elapsedMs);
        System.out.println("------------------------------------------------------------");

        if (totalFailed > 0) {
            System.exit(1);
        }
    }
}
