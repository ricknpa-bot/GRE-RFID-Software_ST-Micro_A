package com.rfidprogrammer;

/**
 * Handles operating time data from NLM0011 block 0A with ECC protection.
 */
public class NLM0011OperatingTime {
    // Constants
    private static final int MAX_COUNTER_VALUE = 65536;  // 16-bit max
    private static final int HOURS_MULTIPLIER = 4;  // Counter value * 4 = actual hours
    
    // Instance variables
    private int operatingHours;     // Actual operating hours
    private int rawCounterValue;    // Raw 16-bit counter value
    private boolean validData;      // Indicates if ECC check passed

    /**
     * Creates a new operating time instance from block 0A data.
     * @param block0A 4-byte array containing operating time data
     * @throws NLM0011ErrorCode if data is invalid or ECC check fails
     */
    public NLM0011OperatingTime(byte[] block0A) throws NLM0011ErrorCode {
        try {
            // Validate input
            if (block0A == null || block0A.length != 4) {
                throw new NLM0011ErrorCode(0x0F, "Invalid block 0A data length");
            }
            
            // Process data with ECC validation
            rawCounterValue = processECCProtectedData(block0A);
            
            // Validate counter range
            if (rawCounterValue < 0 || rawCounterValue > MAX_COUNTER_VALUE) {
                throw new NLM0011ErrorCode(0x0F, 
                    "Counter value out of range: " + rawCounterValue);
            }
            
            operatingHours = rawCounterValue * HOURS_MULTIPLIER;
            validData = true;
            
        } catch (NLM0011ErrorCode e) {
            validData = false;
            throw e;
        } catch (Exception e) {
            validData = false;
            throw new NLM0011ErrorCode(0x0F, 
                "Error processing operating time: " + e.getMessage());
        }
    }

    private int processECCProtectedData(byte[] data) throws NLM0011ErrorCode {
        int result = 0;
        
        // Process 4 nibbles (each with 4 data bits + 3 ECC bits)
        for (int i = 0; i < 4; i++) {
            int nibbleValue = extractAndVerifyNibble(data, i);
            result |= (nibbleValue << (i * 4));
        }
        
        return result;
    }

    private int extractAndVerifyNibble(byte[] data, int nibbleIndex) throws NLM0011ErrorCode {
        try {
            int byteOffset = nibbleIndex / 2;
            int shift = (nibbleIndex % 2) * 4;
            
            // Get 7 bits containing data and ECC
            int bits = (data[byteOffset] >> shift) & 0x7F;
            
            // Extract data bits (D0-D3) and ECC bits (C00-C02)
            int dataBits = (bits >> 3) & 0x0F;  // Upper 4 bits are data
            int eccBits = bits & 0x07;          // Lower 3 bits are ECC
            
            // Verify ECC
            if (!verifyECC(dataBits, eccBits)) {
                throw new NLM0011ErrorCode(0x0F, 
                    "ECC verification failed for nibble " + nibbleIndex);
            }
            
            return dataBits;
        } catch (ArrayIndexOutOfBoundsException e) {
            throw new NLM0011ErrorCode(0x0F, 
                "Invalid data access at nibble " + nibbleIndex);
        }
    }

    private boolean verifyECC(int dataBits, int eccBits) {
        // Calculate syndrome bits
        int s0 = calculateParityBit(dataBits, 0b0111);  // Check bits 0,1,2
        int s1 = calculateParityBit(dataBits, 0b1011);  // Check bits 0,1,3
        int s2 = calculateParityBit(dataBits, 0b1101);  // Check bits 0,2,3
        
        // Compare with stored ECC bits
        return (s0 == (eccBits & 0x1) &&
                s1 == ((eccBits >> 1) & 0x1) &&
                s2 == ((eccBits >> 2) & 0x1));
    }

    private int calculateParityBit(int data, int mask) {
        int count = 0;
        for (int i = 0; i < 4; i++) {
            if ((mask & (1 << i)) != 0 && (data & (1 << i)) != 0) {
                count++;
            }
        }
        return count % 2;
    }

    // Getter methods
    public int getOperatingHours() { return operatingHours; }
    public int getRawCounterValue() { return rawCounterValue; }
    public boolean isValid() { return validData; }

    /**
     * Returns formatted time string in years, days, hours format.
     */
    public String getFormattedTime() {
        if (!validData) return "Invalid Data";
        
        int years = operatingHours / (24 * 365);
        int remainingHours = operatingHours % (24 * 365);
        int days = remainingHours / 24;
        int hours = remainingHours % 24;
        
        return String.format("%dy %dd %dh", years, days, hours);
    }

    // Test method
    public static void main(String[] args) {
        // Test case 1: Valid data
        byte[] testData1 = new byte[]{
            (byte)0x12, (byte)0x34, (byte)0x56, (byte)0x78
        };
        
        try {
            NLM0011OperatingTime test1 = new NLM0011OperatingTime(testData1);
            System.out.println("Test 1:");
            System.out.println("Raw Counter: " + test1.getRawCounterValue());
            System.out.println("Operating Hours: " + test1.getOperatingHours());
            System.out.println("Formatted Time: " + test1.getFormattedTime());
            System.out.println("Valid: " + test1.isValid());
            System.out.println();
        } catch (NLM0011ErrorCode e) {
            System.err.println("Test 1 Error: " + e.getMessage());
        }

        // Test case 2: Invalid data length
        byte[] testData2 = new byte[]{0x00, 0x00};
        try {
            NLM0011OperatingTime test2 = new NLM0011OperatingTime(testData2);
        } catch (NLM0011ErrorCode e) {
            System.err.println("Test 2 Error (Expected): " + e.getMessage());
        }
    }
}