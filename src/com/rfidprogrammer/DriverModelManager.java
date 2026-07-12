package com.rfidprogrammer;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DriverModelManager {
    private List<DriverModel> driverModels;
    private String csvFileName = "driver_models.csv";
    private RFIDCommunicator rfidCommunicator;

    public List<DriverModel> getDriverModels() {
        return new ArrayList<>(driverModels);
    }

    public void validateCurrentInput(String currentStr, int selectedIndex) throws Exception {
        int current = Integer.parseInt(currentStr);
        DriverModel selectedModel = driverModels.get(selectedIndex);
        if (current < selectedModel.getMinCurrent() || current > selectedModel.getMaxCurrent()) {
            throw new Exception("Current must be between " + selectedModel.getMinCurrent() + 
                    " and " + selectedModel.getMaxCurrent() + " mA for Model " + selectedModel.getModelNumber());
        }
    }
    
    public DriverModelManager(RFIDCommunicator rfidCommunicator) {
        this.rfidCommunicator = rfidCommunicator;
        this.driverModels = new ArrayList<>();
        loadDriverModels();
    }

    public void setRFIDCommunicator(RFIDCommunicator rfidCommunicator) {
        this.rfidCommunicator = rfidCommunicator;
    }
    
    
    private void loadDriverModels() {
        String userDir = System.getProperty("user.dir");
        File csvFile = new File(userDir, csvFileName);

        System.out.println("Attempting to load CSV file from: " + csvFile.getAbsolutePath());

        if (!csvFile.exists()) {
            System.err.println("CSV file not found: " + csvFile.getAbsolutePath());
            throw new RuntimeException("CSV file not found: " + csvFile.getAbsolutePath());
        }

        try (BufferedReader br = new BufferedReader(new FileReader(csvFile))) {
            String line;
            boolean isFirstLine = true;
            int lineCount = 0;
            while ((line = br.readLine()) != null) {
                lineCount++;
                if (isFirstLine) {
                    isFirstLine = false;
                    System.out.println("CSV header: " + line);
                    continue; // Skip the header line
                }
                String[] values = line.split(",");
                if (values.length == 8) {
                    try {
                        DriverModel model = new DriverModel(
                            values[0].trim(),
                            values[1].trim(),
                            Integer.parseInt(values[2].trim()),
                            Integer.parseInt(values[3].trim()),
                            Integer.parseInt(values[4].trim()),
                            Integer.parseInt(values[5].trim()),
                            Integer.parseInt(values[6].trim()),
                            values[7].trim()  // Pass the data modulation as a string
                        );
                        driverModels.add(model);
                        System.out.println("Added model: " + model);
                    } catch (NumberFormatException e) {
                        System.err.println("Error parsing numbers in line " + lineCount + ": " + line);
                        System.err.println("Error details: " + e.getMessage());
                    }
                } else {
                    System.err.println("Invalid CSV line at line " + lineCount + ": " + line);
                    System.err.println("Expected 8 values, found " + values.length);
                }
            }
            System.out.println("Total lines read: " + lineCount);
            System.out.println("Total models loaded: " + driverModels.size());
        } catch (FileNotFoundException e) {
            System.err.println("CSV file not found: " + e.getMessage());
            throw new RuntimeException("CSV file not found: " + e.getMessage(), e);
        } catch (IOException e) {
            System.err.println("Error reading CSV file: " + e.getMessage());
            throw new RuntimeException("Error reading CSV file: " + e.getMessage(), e);
        }
    }

   
    public void configureNLM0011(int selectedIndex, int current) throws Exception {
    //public void configureNLM0011(int selectedIndex, int current, String mfgDate) throws Exception {
    if (selectedIndex < 0 || selectedIndex >= driverModels.size()) {
            throw new IllegalArgumentException("Invalid driver model selected");
        }

        DriverModel selectedModel = driverModels.get(selectedIndex);

        try {
            NLM0011Logger.debug("Starting NLM0011 configuration for model: " + 
                selectedModel.getModelNumber());

            // 1. Format and write PWM Period
            int pwmPeriod = 27120000 / selectedModel.getPwmFrequency();
            byte[] pwmData = rfidCommunicator.formatPWMPeriod(
                selectedModel.getPwmFrequency());
            NLM0011Logger.debug("Writing PWM Period - Raw data: 0x" + 
                bytesToHex(pwmData));
            rfidCommunicator.writeSingleBlock((byte)0x0B, pwmData);

            /* Comment out verification
            byte[] readPWM = rfidCommunicator.readSingleBlock(
                rfidCommunicator.getDetectedUIDs().get(0), (byte)0x0B);
            NLM0011Logger.debug("Verify PWM Period - Read back: 0x" + 
                bytesToHex(readPWM));
            */

            // 2. Calculate and write duty cycle
            int maxDuty = selectedModel.getMaxPwmDutyCycle();
            double dutyCycle = (current / (double)selectedModel.getMaxCurrent());
            if (maxDuty == 50) {
                dutyCycle = dutyCycle * 0.5;  // Scale to 50% max
            }
            int dutyValue = (int)(pwmPeriod * dutyCycle);
            byte[] dutyData = new byte[4];
            dutyData[3] = (byte)(dutyValue & 0xFF);
            dutyData[2] = (byte)((dutyValue >> 8) & 0xFF);
            dutyData[1] = 0;
            dutyData[0] = 0;
            //dutyData[0] = 0; // Unused byte
            //dutyData[1] = 0; // Unused byte
            //dutyData[2] = (byte)((dutyValue >> 8) & 0xFF); // Most significant byte
            //dutyData[3] = (byte)(dutyValue & 0xFF);       // Least significant byte
            //dutyData[0] = 0; // Unused byte
            //dutyData[1] = 0; // Unused byte
            //dutyData[2] = (byte)(dutyValue & 0xFF);       // LSB
            //dutyData[3] = (byte)((dutyValue >> 8) & 0xFF); // MSB
         // Assign Duty Cycle to the correct bytes (3 and 2)
            //dutyData[3] = (byte)((targetDuty >> 8) & 0xFF);  // MSB
           // dutyData[2] = (byte)(targetDuty & 0xFF);        // LSB
           // dutyData[0] = 0;  // Unused byte
            //dutyData[1] = 0;  // Unused byte


            
         // Log prepared data
            NLM0011Logger.debug(String.format("Duty Data for Block 00H: 0x%02X%02X%02X%02X",
                    dutyData[3], dutyData[2], dutyData[1], dutyData[0]));

            //NLM0011Logger.debug("Writing Duty Cycle - Raw data: 0x" + 
               // bytesToHex(dutyData));
            rfidCommunicator.writeSingleBlock((byte)0x00, dutyData);

            // 3. Write model and version
            NLM0011Logger.debug("Writing Model/Version data");
            rfidCommunicator.writeModelAndVersion(
            //rfidCommunicator.writeModelVersionAndMfg(
            selectedModel.getModelNumber(),
            selectedModel.getVersion());
            
            
            /* Comment out all verification reads
            for (byte block = 0x04; block <= 0x07; block++) {
                byte[] readBlock = rfidCommunicator.readSingleBlock(
                    rfidCommunicator.getDetectedUIDs().get(0), block);
                NLM0011Logger.debug("Verify Block " + String.format("0x%02X", block) + 
                    " - Read back: 0x" + bytesToHex(readBlock));
            }
            */

            NLM0011Logger.debug("Configuration completed successfully");

        } catch (Exception e) {
            NLM0011Logger.error("Failed to configure NLM0011", e);
            throw e;
        }
    }
    
    

    // Add helper method for hex conversion
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
    
    

    public int getCurrentModelDataModulation(int selectedIndex) {
        if (selectedIndex < 0 || selectedIndex >= driverModels.size()) {
            throw new IllegalArgumentException("Invalid driver model selected");
        }
        return driverModels.get(selectedIndex).getDataModulation();
    }
}