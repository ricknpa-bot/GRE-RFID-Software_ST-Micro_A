package com.rfidprogrammer;

import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Utility class for NLM0011 logging functionality.
 * Provides centralized logging capabilities for debugging, error tracking,
 * and data validation issues in the RFID Driver Programming Utility.
 */
public class NLM0011Logger {
    // Configuration constants
    private static final boolean DEBUG_LOGGING = true;  // Master switch for debug logging
    private static final String LOG_FILE = "nlm0011_debug.log";
    private static final SimpleDateFormat TIMESTAMP_FORMAT = 
        new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");

    // Log message types
    public enum LogLevel {
        INFO,    // Normal operational messages (tag reads, user actions)
        DEBUG,   // Detailed debugging information (data processing details)
        WARNING, // Potential issues (invalid data, out of range values)
        ERROR    // Serious issues (read/write failures, communication errors)
    }

    /**
     * Logs a message with specified severity level.
     * @param level The severity level of the message
     * @param message The message to log
     * @param throwable Optional exception to log (can be null)
     */
    public static void log(LogLevel level, String message, Throwable throwable) {
        if (!DEBUG_LOGGING && level == LogLevel.DEBUG) {
            return;  // Skip debug messages if debug logging is disabled
        }

        try {
            String timestamp = TIMESTAMP_FORMAT.format(new Date());
            StringBuilder logEntry = new StringBuilder()
                .append(timestamp)
                .append(" [").append(level).append("] ")
                .append(message);

            // Add exception details if provided
            if (throwable != null) {
                logEntry.append("\nException: ")
                       .append(throwable.getClass().getName())
                       .append(": ")
                       .append(throwable.getMessage());
                
                // Add stack trace for ERROR level
                if (level == LogLevel.ERROR) {
                    logEntry.append("\nStack trace:\n");
                    for (StackTraceElement element : throwable.getStackTrace()) {
                        logEntry.append("\tat ").append(element.toString()).append("\n");
                    }
                }
            }

            // Write to file
            try (FileWriter fw = new FileWriter(LOG_FILE, true)) {
                fw.write(logEntry.toString() + "\n");
            }

            // Also print to console based on severity
            if (level == LogLevel.ERROR) {
                System.err.println(logEntry.toString());
            } else if (level != LogLevel.DEBUG || DEBUG_LOGGING) {
                System.out.println(logEntry.toString());
            }

        } catch (Exception e) {
            System.err.println("Failed to write to log file: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Logs standard operational information.
     * Use for normal events like successful reads/writes.
     * @param message The information message to log
     */
    public static void info(String message) {
        log(LogLevel.INFO, message, null);
    }

    /**
     * Logs detailed debugging information.
     * Use for development and troubleshooting details.
     * @param message The debug message to log
     */
    public static void debug(String message) {
        log(LogLevel.DEBUG, message, null);
    }

    /**
     * Logs warning messages for potential issues.
     * Use for non-critical problems that don't stop operation.
     * @param message The warning message to log
     */
    public static void warning(String message) {
        log(LogLevel.WARNING, message, null);
    }

    /**
     * Logs error messages with exception details.
     * Use for critical issues that affect operation.
     * @param message The error message to log
     * @param throwable The associated exception
     */
    public static void error(String message, Throwable throwable) {
        log(LogLevel.ERROR, message, throwable);
    }

    /**
     * Logs error messages without exception details.
     * Use for critical issues where no exception is available.
     * @param message The error message to log
     */
    public static void error(String message) {
        log(LogLevel.ERROR, message, null);
    }
}