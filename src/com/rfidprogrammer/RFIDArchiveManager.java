package com.rfidprogrammer;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;


public class RFIDArchiveManager {
    private static final String ARCHIVE_FOLDER_NAME = "RFID Data Archive";
    private static final String PROPERTIES_FILE = "archive_settings.properties";
    private File currentArchiveFolder;
    private Properties settings;
    private SimpleDateFormat filenameDateFormat;
    private SimpleDateFormat timestampFormat;
    
    public RFIDArchiveManager() {
        filenameDateFormat = new SimpleDateFormat("yyyyMMdd");
        timestampFormat = new SimpleDateFormat("HH:mm:ss.SSS");
        settings = new Properties();
        loadSettings();
        initializeArchiveFolder();
    }
    
    private void loadSettings() {
        File propFile = new File(PROPERTIES_FILE);
        if (propFile.exists()) {
            try (FileInputStream in = new FileInputStream(propFile)) {
                settings.load(in);
                String savedPath = settings.getProperty("archivePath");
                if (savedPath != null && new File(savedPath).exists()) {
                    currentArchiveFolder = new File(savedPath);
                    return;
                }
            } catch (IOException e) {
                NLM0011Logger.error("Error loading archive settings", e);
            }
        }
        // If no valid saved path, use desktop default
        setDefaultArchiveFolder();
    }
    
    private void setDefaultArchiveFolder() {
        String desktopPath = System.getProperty("user.home") + File.separator + "Desktop";
        currentArchiveFolder = new File(desktopPath, ARCHIVE_FOLDER_NAME);
    }
    
    private void saveSettings() {
        try (FileOutputStream out = new FileOutputStream(PROPERTIES_FILE)) {
            settings.setProperty("archivePath", currentArchiveFolder.getAbsolutePath());
            settings.store(out, "RFID Archive Settings");
        } catch (IOException e) {
            NLM0011Logger.error("Error saving archive settings", e);
        }
    }
    
    private void initializeArchiveFolder() {
        if (!currentArchiveFolder.exists()) {
            if (!currentArchiveFolder.mkdirs()) {
                NLM0011Logger.error("Failed to create archive folder: " + currentArchiveFolder.getAbsolutePath());
                throw new RuntimeException("Failed to create archive folder");
            }
        }
    }
    
    public void changeArchiveLocation() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Select Archive Folder Location");
        
        if (chooser.showDialog(null, "Select") == JFileChooser.APPROVE_OPTION) {
            File newLocation = new File(chooser.getSelectedFile(), ARCHIVE_FOLDER_NAME);
            if (!newLocation.exists()) {
                if (!newLocation.mkdirs()) {
                    JOptionPane.showMessageDialog(null, 
                        "Could not create archive folder at selected location",
                        "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            currentArchiveFolder = newLocation;
            saveSettings();
        }
    }
    
    public File getCurrentArchiveFile() {
        String filename = "RFID_Data_" + filenameDateFormat.format(new Date()) + ".csv";
        return new File(currentArchiveFolder, filename);
    }
    
    public void appendOperationData(String uid, String model, String version, 
                                  int current, double dutyCycle, double freq, 
                                  String mfgDate, String status, String operationType) {
        File csvFile = getCurrentArchiveFile();
        boolean isNewFile = !csvFile.exists();
        
        try (FileWriter fw = new FileWriter(csvFile, true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter out = new PrintWriter(bw)) {
            
            // Write headers if new file
            if (isNewFile) {
                out.println("Time,Date,UID,Model,Version,Current(mA),Duty%,Freq(khz),MfgDate,Status,Operation");
            }
            
            // Write data
            out.printf("%s,%s,%s,%s,%s,%d,%.1f,%.1f,%s,%s,%s%n",
                timestampFormat.format(new Date()),
                new SimpleDateFormat("MM/dd/yyyy").format(new Date()),
                uid,
                model,
                version,
                current,
                dutyCycle,
                freq,
                mfgDate,
                status,
                operationType
            );
            
        } catch (IOException e) {
            NLM0011Logger.error("Error writing to archive file", e);
        }
    }
}