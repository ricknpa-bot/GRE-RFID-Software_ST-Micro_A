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
        throw new UnsupportedOperationException("NLM0011 configuration not supported in ST25DV factory app");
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