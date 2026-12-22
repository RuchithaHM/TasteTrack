package com.tastetrack.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Shared validation helpers for student IDs, passwords, ratings, and text fields.
 */
public final class ValidationUtil {
    private static final Pattern STUDENT_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{3,24}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_.-]{3,30}$");
    private static final Pattern ROOM_PATTERN = Pattern.compile("^[A-Za-z0-9-]{1,12}$");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new AppException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String validateLength(String value, String fieldName, int minLen, int maxLen) {
        String trimmed = requireNonBlank(value, fieldName);
        if (trimmed.length() < minLen) {
            throw new AppException(fieldName + " must be at least " + minLen + " characters.");
        }
        if (trimmed.length() > maxLen) {
            throw new AppException(fieldName + " must not exceed " + maxLen + " characters.");
        }
        return trimmed;
    }

    public static String validateOptionalLength(String value, String fieldName, int maxLen) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLen) {
            throw new AppException(fieldName + " must not exceed " + maxLen + " characters.");
        }
        return trimmed;
    }

    public static String validateStudentId(String studentId) {
        String trimmed = requireNonBlank(studentId, "Student ID").toUpperCase();
        if (!STUDENT_ID_PATTERN.matcher(trimmed).matches()) {
            throw new AppException("Student ID must be 3-24 characters using letters, numbers, '-' or '_'.");
        }
        return trimmed;
    }

    public static String validateUsername(String username) {
        String trimmed = requireNonBlank(username, "Username");
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new AppException("Username must be 3-30 characters using letters, numbers, '.', '-' or '_'.");
        }
        return trimmed;
    }

    public static String validateRoomNumber(String roomNumber) {
        String trimmed = requireNonBlank(roomNumber, "Room number").toUpperCase();
        if (!ROOM_PATTERN.matcher(trimmed).matches()) {
            throw new AppException("Room number must be 1-12 characters using letters, numbers, or '-'.");
        }
        return trimmed;
    }

    public static void validatePassword(char[] password, char[] confirmPassword) {
        if (password == null || password.length < 8) {
            throw new AppException("Password must be at least 8 characters long.");
        }
        if (password.length > 128) {
            throw new AppException("Password must not exceed 128 characters.");
        }
        if (confirmPassword == null || !java.util.Arrays.equals(password, confirmPassword)) {
            throw new AppException("Password and confirmation do not match.");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password) {
            if (Character.isLetter(c)) hasLetter = true;
            if (Character.isDigit(c)) hasDigit = true;
        }
        if (!hasLetter || !hasDigit) {
            throw new AppException("Password must include at least one letter and one number.");
        }
    }

    public static int validateRating(int rating, String metricName) {
        if (rating < 1 || rating > 5) {
            throw new AppException(metricName + " rating must be between 1 and 5.");
        }
        return rating;
    }

    public static LocalDate parseDate(String text, String fieldName) {
        String trimmed = requireNonBlank(text, fieldName);
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new AppException(fieldName + " must use YYYY-MM-DD format.");
        }
    }
}
