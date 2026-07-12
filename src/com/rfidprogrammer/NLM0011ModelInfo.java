package com.rfidprogrammer;


public class NLM0011ModelInfo {
    // Memory block constants
    public static final byte MODEL_BLOCK_1 = 0x04;
    public static final byte MODEL_BLOCK_2 = 0x05;
    public static final byte MODEL_BLOCK_3 = 0x06;
    public static final byte MODEL_BLOCK_4 = 0x07;
    
    // Character limits
    public static final int MODEL_MAX_LENGTH = 15;
    public static final int VERSION_MAX_LENGTH = 3;
    
    // Validation patterns
    private static final String MODEL_PATTERN = "^[A-Z0-9-]{1,15}$";
    private static final String VERSION_PATTERN = "^[A-Z0-9]{1}\\.[0-9]{1}$";
    
    public static boolean isValidModelNumber(String model) {
        if (model == null || model.isEmpty()) {
            NLM0011Logger.warning("Model number validation failed: null or empty");
            return false;
        }
        boolean isValid = model.matches(MODEL_PATTERN);
        if (!isValid) {
            NLM0011Logger.warning("Model number validation failed: " + model);
        }
        return isValid;
    }
    
    public static boolean isValidVersion(String version) {
        if (version == null || version.isEmpty()) {
            NLM0011Logger.warning("Version validation failed: null or empty");
            return false;
        }
        boolean isValid = version.matches(VERSION_PATTERN);
        if (!isValid) {
            NLM0011Logger.warning("Version validation failed: " + version);
        }
        return isValid;
    }
}
