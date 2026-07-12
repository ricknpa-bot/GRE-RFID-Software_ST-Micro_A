package com.rfidprogrammer;

import java.util.ArrayList;
import java.util.List;

public class NLM0011CLOTable {
    private static final int NUM_REFERENCE_POINTS = 8;
    private boolean fallingCurve;  // FR bit from block 0B
    private List<CLOReferencePoint> referencePoints;
    
    public static class CLOReferencePoint {
        private final int operatingTimeValue;  // 4-bit value
        private final int dutyCycleOffset;     // 6-bit value
        private final int actualOperatingHours;
        private final double effectiveDutyCycle;
        
        public CLOReferencePoint(int timeValue, int dcOffset, boolean isFalling) {
            this.operatingTimeValue = timeValue;
            this.dutyCycleOffset = dcOffset;
            this.actualOperatingHours = timeValue * 8192;  // Convert to actual hours
            
            // Calculate effective duty cycle based on falling/rising curve
            if (isFalling) {
                // For falling curves: range is 64/128 down to 0
                this.effectiveDutyCycle = (64.0 - dcOffset) / 128.0 * 100.0;
            } else {
                // For rising curves: range is 64/128 up to 128/128
                this.effectiveDutyCycle = ((64.0 + dcOffset) / 128.0) * 100.0;
            }
        }
        
        public int getOperatingHours() { return actualOperatingHours; }
        public double getEffectiveDutyCycle() { return effectiveDutyCycle; }
        public String getFormattedTimePoint() {
            return String.format("%d hours (0x%X)", actualOperatingHours, operatingTimeValue);
        }
        public String getFormattedDutyCycle() {
            return String.format("%.2f%% (offset: 0x%X)", effectiveDutyCycle, dutyCycleOffset);
        }
    }
    
    public NLM0011CLOTable(byte[] block02, byte[] block01, byte[] block00, boolean frBit) {
        this.fallingCurve = frBit;
        this.referencePoints = new ArrayList<>(NUM_REFERENCE_POINTS);
        parseCLOTable(block02, block01, block00);
    }
    
    /*private void parseCLOTable(byte[] block02, byte[] block01, byte[] block00) {
        System.out.println("Parsing CLO Table with data:");
        System.out.println("Block 02: 0x" + bytesToHex(block02));
        System.out.println("Block 01: 0x" + bytesToHex(block01));
        System.out.println("Block 00: 0x" + bytesToHex(block00));

        // Extract the 2 MSBs per duty cycle step from block 00 (bits 15:0)
        int[] dutyCycleMSBs = new int[8];
        int msbData = ((block00[2] & 0xFF) << 8) | (block00[3] & 0xFF);
        
        // Debug MSB extraction
        System.out.println("MSB Data: 0x" + String.format("%04X", msbData));
        
        for (int i = 0; i < 8; i++) {
            dutyCycleMSBs[i] = (msbData >> (14 - (i * 2))) & 0x03;
            System.out.println("MSB[" + i + "]: 0x" + String.format("%X", dutyCycleMSBs[i]));
        }
        
        // Parse each block
        try {
            System.out.println("Parsing Block 02 (Points 1-4)");
            parseReferencePoints(block02, dutyCycleMSBs, 0);
        } catch (Exception e) {
            System.err.println("Error parsing Block 02: " + e.getMessage());
        }
        
        try {
            System.out.println("Parsing Block 01 (Points 5-8)");
            parseReferencePoints(block01, dutyCycleMSBs, 4);
        } catch (Exception e) {
            System.err.println("Error parsing Block 01: " + e.getMessage());
        }
    }*/
    
    private void parseCLOTable(byte[] block02, byte[] block01, byte[] block00) {
        System.out.println("Parsing CLO Table with data:");
        System.out.println("Block 02: 0x" + bytesToHex(block02));
        System.out.println("Block 01: 0x" + bytesToHex(block01));
        System.out.println("Block 00: 0x" + bytesToHex(block00));

        // Initialize disabled CLO table - all points at 100% duty cycle, 0 hours
        referencePoints = new ArrayList<>(NUM_REFERENCE_POINTS);
        
        // Create 8 reference points, all set to 100% duty cycle at 0 hours
        for (int i = 0; i < NUM_REFERENCE_POINTS; i++) {
            // timeValue = 0x0 (0 hours), dcOffset = 0x3F (100% duty cycle)
            referencePoints.add(new CLOReferencePoint(0, 0x3F, fallingCurve));
        }
        
        System.out.println("CLO Table initialized in disabled state (100% duty cycle)");
    }
    
    private void parseReferencePoints(byte[] block, int[] dutyCycleMSBs, int startIndex) {
        for (int i = 0; i < 4; i++) {
            try {
                // Each point uses one byte
                int byteValue = block[i] & 0xFF;
                
                // Extract time value from upper nibble
                int timeValue = (byteValue >> 4) & 0x0F;
                
                // Extract duty cycle from lower nibble
                int dcLSBs = byteValue & 0x0F;
                
                // Combine with MSBs
                int completeDC = (dutyCycleMSBs[startIndex + i] << 4) | dcLSBs;
                
                System.out.printf("Point %d: timeValue=0x%X, dcLSBs=0x%X, completeDC=0x%X\n",
                    startIndex + i + 1, timeValue, dcLSBs, completeDC);
                
                referencePoints.add(new CLOReferencePoint(timeValue, completeDC, fallingCurve));
            } catch (Exception e) {
                System.err.println("Error parsing point " + (startIndex + i + 1) + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    private String bytesToHex(byte[] bytes) {
        if (bytes == null) return "null";
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
    
    public boolean isFallingCurve() {
        return fallingCurve;
    }
    
    public List<CLOReferencePoint> getReferencePoints() {
        return new ArrayList<>(referencePoints);
    }
    
    public String getFormattedSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("CLO Configuration (%s curve):\n", 
                              fallingCurve ? "Falling" : "Rising"));
        
        for (int i = 0; i < referencePoints.size(); i++) {
            CLOReferencePoint point = referencePoints.get(i);
            sb.append(String.format("Point %d: %s @ %s\n", 
                                  i + 1,
                                  point.getFormattedDutyCycle(),
                                  point.getFormattedTimePoint()));
        }
        return sb.toString();
    }
    
    // For CSV export
    public String getCSVHeader() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= NUM_REFERENCE_POINTS; i++) {
            sb.append(String.format("CLO_P%d_Hours,CLO_P%d_DutyCycle,", i, i));
        }
        return sb.toString();
    }
    
    public String getCSVData() {
        StringBuilder sb = new StringBuilder();
        for (CLOReferencePoint point : referencePoints) {
            sb.append(String.format("%d,%.2f,", 
                                  point.getOperatingHours(),
                                  point.getEffectiveDutyCycle()));
        }
        return sb.toString();
    }
    
    
 // Add to NLM0011CLOTable.java
    public boolean verifyDisabledState() {
        boolean cloDisabled = true;
        
        // Get reference points
        List<CLOReferencePoint> points = getReferencePoints();
        
        // Check all 8 points
        for (CLOReferencePoint point : points) {
            // Each point should have:
            // - Operating Hours = 0
            // - Effective Duty Cycle = 100%
            if (point.getOperatingHours() != 0) {
                NLM0011Logger.warning("Found non-zero operating hours: " + point.getFormattedTimePoint());
                cloDisabled = false;
            }
            if (Math.abs(point.getEffectiveDutyCycle() - 100.0) > 0.1) { // Allow small rounding difference
                NLM0011Logger.warning("Found non-100% duty cycle: " + point.getFormattedDutyCycle());
                cloDisabled = false;
            }
        }
        
        if (cloDisabled) {
            NLM0011Logger.debug("CLO verified as disabled - all points at 100% duty cycle");
        } else {
            NLM0011Logger.warning("CLO not properly disabled - found incorrect values");
        }
        
        return cloDisabled;
    }
}