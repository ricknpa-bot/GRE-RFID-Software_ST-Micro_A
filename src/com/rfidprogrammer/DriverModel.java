package com.rfidprogrammer;


public class DriverModel {
    private String modelNumber;
    private String version;
    private int minCurrent;
    private int maxCurrent;
    private int pwmFrequency;
    private int maxPwmDutyCycle;
    private int pwmResolution;
    private int dataModulation;
    

    // Constructor
    public DriverModel(String modelNumber, String version, int minCurrent, int maxCurrent, 
            int pwmFrequency, int maxPwmDutyCycle, int pwmResolution, String dataModulation) {  
       this.modelNumber = modelNumber;
       this.version = version;
       this.minCurrent = minCurrent;
       this.maxCurrent = maxCurrent;
       this.pwmFrequency = pwmFrequency;
       this.maxPwmDutyCycle = maxPwmDutyCycle;
       this.pwmResolution = pwmResolution;
       this.dataModulation = parseDataModulation(dataModulation);
    }

    private int parseDataModulation(String dataModulation) {
        return Integer.parseInt(dataModulation.replace("%", ""));
    }

    // Getters for all fields


     public String getModelNumber() {
        return modelNumber;
    }
     
     public String getVersion() {
         return version;
     }

    public int getMinCurrent() {
        return minCurrent;
    }

    public int getMaxCurrent() {
        return maxCurrent;
    }

    public int getPwmFrequency() {
        return pwmFrequency;
    }
    
    public int getMaxPwmDutyCycle() {
        return maxPwmDutyCycle;
    }
    
    public int getPwmResolution() {
        return pwmResolution;
    }
    
    public int getDataModulation() {
        return dataModulation;
    }

    @Override
    public String toString() {
        return "DriverModel{" +
               "modelNumber='" + modelNumber + '\'' +
               ", version='" + version + '\'' +
               ", minCurrent=" + minCurrent +
               ", maxCurrent=" + maxCurrent +
               ", pwmFrequency=" + pwmFrequency +
               ", maxPwmDutyCycle=" + maxPwmDutyCycle +
               ", pwmResolution="  + pwmResolution +
               '}';
    }
}