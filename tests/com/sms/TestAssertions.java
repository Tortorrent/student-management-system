package com.sms;

import java.util.Objects;

/**
 * Minimal zero-dependency assertion utilities for the test suite.
 */
public final class TestAssertions {

    private TestAssertions() {
    }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Expected true: " + message);
        }
    }

    public static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError("Expected false: " + message);
        }
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " | expected: <" + expected + "> but was: <" + actual + ">");
        }
    }

    public static void assertDoubleEquals(double expected, double actual, double delta, String message) {
        if (Double.isNaN(actual) || Math.abs(expected - actual) > delta) {
            throw new AssertionError(message + " | expected: <" + expected + "> (+/- " + delta
                    + ") but was: <" + actual + ">");
        }
    }

    public static void assertContains(String haystack, String needle, String message) {
        if (haystack == null || !haystack.contains(needle)) {
            throw new AssertionError(message + " | expected output to contain <" + needle + ">");
        }
    }

    public static <T extends Throwable> T assertThrows(Class<T> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (expectedType.isInstance(ex)) {
                return expectedType.cast(ex);
            }
            throw new AssertionError(message + " | expected " + expectedType.getSimpleName()
                    + " but got " + ex.getClass().getSimpleName() + ": " + ex.getMessage(), ex);
        }
        throw new AssertionError(message + " | expected " + expectedType.getSimpleName() + " but nothing was thrown.");
    }
}
