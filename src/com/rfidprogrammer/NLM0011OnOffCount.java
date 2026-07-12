package com.rfidprogrammer;

/**
 * Handles On/Off count and switch off time data from NLM0011 block 09.
 */
public class NLM0011OnOffCount {
    // Constants
    private static final int MAX_COUNTER_VALUE = 65535;  // 16-bit max
    private static final int MAX_HOURS = 3;      // 2-bit max
    private static final int MAX_MINUTES = 59;   // 6-bit max
    
    // Instance variables
    private int onOffCount;         // Number of power cycles
    private int switchOffHours;     // Hours part of last switch off time
    private int switchOffMinutes;   // Minutes part of last switch off time
    private boolean validData;      // Indicates if ECC check passed
    
    /**
     * Creates a new instance from block 09 data.
     * @param block09 4-byte array containing on/off count and switch off time
     * @throws NLM0011ErrorCode if data is invalid or ECC check fails
     */
    public NLM0011OnOffCount(byte[] block09) throws NLM0011ErrorCode {
        try {
            // Validate input
            if (block09 == null || block09.length != 4) {
                throw new NLM0011ErrorCode(0x0F, "Invalid block 09 data length");
            }
            
            // Process counter with ECC validation (first 2 bytes)
            onOffCount = processECCProtectedCounter(block09);
            
            // Process switch off time (last 2 bytes)
            processSwitchOffTime(block09);
            
            validData = true;
            
        } catch (NLM0011ErrorCode e) {
            validData = false;
            throw e;
        } catch (Exception e) {
            validData = false;
            throw new NLM0011ErrorCode(0x0F, 
                "Error processing on/off count data: " + e.getMessage());
        }
    }
    
    private int processECCProtectedCounter(byte[] data) throws NLM0011ErrorCode {
        int result = 0;
        
        // Process 4 nibbles for 16-bit counter
        for (int i = 0; i < 4; i++) {
            int nibbleValue = extractAndVerifyNibble(data, i);
            result |= (nibbleValue << (i * 4));
        }
        
        if (result > MAX_COUNTER_VALUE) {
            throw new NLM0011ErrorCode(0x0F, 
                "Counter value out of range: " + result);
        }
        
        return result;
    }
    
    private void processSwitchOffTime(byte[] data) throws NLM0011ErrorCode {
        // Extract hours (2 bits) and minutes (6 bits) with ECC protection
        int timeNibble = extractAndVerifyNibble(data, 4);  // Fifth nibble
        
        switchOffHours = (timeNibble >> 2) & 0x03;    // Upper 2 bits
        switchOffMinutes = ((timeNibble & 0x03) << 4); // Lower 2 bits
        
        // Get remaining minute bits from sixth nibble
        timeNibble = extractAndVerifyNibble(data, 5);
        switchOffMinutes |= (timeNibble & 0x0F);      // Lower 4 bits
        
        // Validate ranges
        if (switchOffHours > MAX_HOURS) {
            throw new NLM0011ErrorCode(0x0F, 
                "Invalid hours value: " + switchOffHours);
        }
        if (switchOffMinutes > MAX_MINUTES) {
            throw new NLM0011ErrorCode(0x0F, 
                "Invalid minutes value: " + switchOffMinutes);
        }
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
        int s0 = calculateParityBit(dataBits, 0b0111);
        int s1 = calculateParityBit(dataBits, 0b1011);
        int s2 = calculateParityBit(dataBits, 0b1101);
        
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
    public int getOnOffCount() { return onOffCount; }
    public int getSwitchOffHours() { return switchOffHours; }
    public int getSwitchOffMinutes() { return switchOffMinutes; }
    public boolean isValid() { return validData; }
    
    /**
     * Returns formatted switch off time string.
     */
    public String getFormattedSwitchOffTime() {
        if (!validData) return "Invalid Data";
        return String.format("%dh %02dm", switchOffHours, switchOffMinutes);
    }
    
    /**
     * Returns formatted string of all data.
     */
    @Override
    public String toString() {
        if (!validData) return "Invalid On/Off Count Data";
        return String.format("Power Cycles: %d, Last Switch Off: %s",
            onOffCount, getFormattedSwitchOffTime());
    }
    
    /**
     * Test method
     */
    public static void main(String[] args) {
        // Test case 1: Valid data
        byte[] testData1 = new byte[]{
            (byte)0x12, (byte)0x34, (byte)0x56, (byte)0x78
        };
        
        try {
            NLM0011OnOffCount test1 = new NLM0011OnOffCount(testData1);
            System.out.println("Test 1:");
            System.out.println("On/Off Count: " + test1.getOnOffCount());
            System.out.println("Switch Off Time: " + test1.getFormattedSwitchOffTime());
            System.out.println("Valid: " + test1.isValid());
            System.out.println();
        } catch (NLM0011ErrorCode e) {
            System.err.println("Test 1 Error: " + e.getMessage());
        }

        // Test case 2: Invalid data length
        byte[] testData2 = new byte[]{0x00, 0x00};
        try {
            NLM0011OnOffCount test2 = new NLM0011OnOffCount(testData2);
        } catch (NLM0011ErrorCode e) {
            System.err.println("Test 2 Error (Expected): " + e.getMessage());
        }
    }
}
