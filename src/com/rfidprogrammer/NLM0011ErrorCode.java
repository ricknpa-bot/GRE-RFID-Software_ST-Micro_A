package com.rfidprogrammer;

public class NLM0011ErrorCode extends Exception {
    private int errorCode;

    public NLM0011ErrorCode(int errorCode) {
        super(getErrorText(errorCode));
        this.errorCode = errorCode;
    }

    public NLM0011ErrorCode(int errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public int getErrorCode() {
        return errorCode;
    }

    public static String getErrorText(int errorCode) {
        switch (errorCode) {
            case 0x01:
                return "The command is not supported";
            case 0x0F:
                return "Error with no specific information given or a specific error code is not supported";
            case 0x10:
                return "The specified block is not available (does not exist)";
            case 0x12:
                return "The specified block is locked and cannot be changed (read only)";
            case 0x95:
                return "ISO15693 specific error";
            // Add more specific error cases as needed
            default:
                return "Unknown error code: " + errorCode;
        }
    }

    public static void handleReadError(int errorCode) throws NLM0011ErrorCode {
        throw new NLM0011ErrorCode(errorCode);
    }
}