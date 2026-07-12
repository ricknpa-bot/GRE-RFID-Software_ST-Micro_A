  package com.rfidprogrammer;
/*This is the GRE Alpha Manufacturing version of the RFID PC software*/
  
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;

@SuppressWarnings("unused")

public class RFIDDriverProgrammingUtility extends javax.swing.JFrame {
    private static final long serialVersionUID = 1L;

    private RFIDCommunicator rfidCommunicator;
    private RFIDArchiveManager archiveManager;
    private DriverModelManager driverModelManager;
    private String mfgDateCode;
    private String memoField;
    
 // Add after existing private fields
    private Timer autoModeTimer;
    private boolean isAutoModeRunning = false;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy");
    private StringBuilder autoModeLog = new StringBuilder();
    private Font monospaceFont = new Font(Font.MONOSPACED, Font.PLAIN, 18);
    
    
    // Declare components here
    private JPanel headerPanel, mainPanel, leftPanel, rightPanel, tabPanel;
    private JLabel logoLabel, titleLabel, rfidReaderInfoLabel;
    private JButton driverSettingsBtn; // constantLightOutputBtn, driverDiagnosticsBtn;
    private JComboBox<String> driverModelComboBox;
    private JTextField driverOutputCurrentField, voutMinField, voutMaxField;
    private JToggleButton enableProgrammingScreenBtn;
    private JButton searchDriversBtn, readSelectedDriversBtn;
    private JButton writeAllDriversBtn, startAutomodeBtn, stopAutomodeBtn, printWriteSummaryBtn;
    private JButton changeFolderBtn; //saveProfileBtn, loadProfileBtn, eraseSelectedDriversBtn, eraseAllDriversBtn;
    //private JTextField expectedNumberOfDriversField, profileNameField;
    private JTextArea driversDetectedList;
    private JLabel automodeStatusLabel;
    private JCheckBox connectRFIDReaderCheck;// historicalEraseCheck, outputCurrentCheck;
    private JButton exitBtn;
 
    private JTextField resultField;
    private JCheckBox dataModulationCheck;
    private JTextField dateCodeField;
    private JTextField memoTextField;
    
    private JDialog autoModeDialog;
    private JLabel statusLabel;
    private JLabel timerLabel;
    private JLabel countLabel;
    private Timer blinkTimer;
    private Timer countdownTimer;
    private int countdownSeconds = 30;
    private int totalDrivers = 0;
    private int successCount =0;
    private Set<String> processedUIDs = new HashSet<>();
    private boolean isAutoModeActive = false;
    private String mfgDateCodeForAutoMode;  // Stores date code for auto mode session

    // Font constants
    private static final Font HEADER_FONT = new Font(Font.MONOSPACED, Font.BOLD, 14);
    private static final Font DATA_FONT = new Font(Font.MONOSPACED, Font.PLAIN, 14);

    public RFIDDriverProgrammingUtility() {
        initComponents();
        initializeManagers();
        createComponents();
        setupCustomComponents();
        archiveManager = new RFIDArchiveManager();

        try {
            loadDriverModels();
            System.out.println("Driver models loaded: " + driverModelManager.getDriverModels().size());
        } catch (RuntimeException e) {
            System.err.println("Failed to load driver models: " + e.getMessage());
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                "Failed to load driver models: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
            // Disable relevant UI components
            driverModelComboBox.setEnabled(false);
            driverOutputCurrentField.setEnabled(false);
            voutMinField.setEnabled(false);
            voutMaxField.setEnabled(false);
            writeAllDriversBtn.setEnabled(false);
            
        }
        
        setupButtonLogic();

        // Set initial state
        enableProgrammingScreenBtn.setEnabled(false);
        setRightPanelEnabled(false);
        updateEnableProgrammingScreenButton();
    }

    private void initializeManagers() {
        driverModelManager = new DriverModelManager(null); // Temporarily pass null
        rfidCommunicator = new RFIDCommunicator(driverModelManager);
        driverModelManager.setRFIDCommunicator(rfidCommunicator); // Set the communicator after initialization
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">
    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 400, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 300, Short.MAX_VALUE)
        );

        pack();
    }                 

 // Custom method to set up additional components and layout
        
                         

    private void createComponents() {
        // Initialize all components here
        headerPanel = new JPanel();
        mainPanel = new JPanel();
        leftPanel = new JPanel();
        rightPanel = new JPanel();
        tabPanel = new JPanel();
        logoLabel = new JLabel();
        titleLabel = new JLabel("RFID DRIVER PROGRAMMING UTILITY");
        rfidReaderInfoLabel = new JLabel("");
        driverSettingsBtn = new JButton("Driver Settings");
        //constantLightOutputBtn = new JButton("Constant Light Output");
        //driverDiagnosticsBtn = new JButton("Driver Diagnostics");
        driverModelComboBox = new JComboBox<>();
        driverOutputCurrentField = new JTextField();
        voutMinField = new JTextField();
        voutMaxField = new JTextField();
        enableProgrammingScreenBtn = new JToggleButton("Enable Programming Screen");
        searchDriversBtn = new JButton("Search Drivers");
        readSelectedDriversBtn = new JButton("Read Detected Drivers");
        writeAllDriversBtn = new JButton("Write All Drivers");
        startAutomodeBtn = new JButton("Start Automode");
        stopAutomodeBtn = new JButton("Stop Automode");
        printWriteSummaryBtn = new JButton("Print Read/Write Summary");
        changeFolderBtn = new JButton("Change Archive Folder");
        //saveProfileBtn = new JButton("Save Profile");
        //loadProfileBtn = new JButton("Load Profile");
        //eraseSelectedDriversBtn = new JButton("Erase Selected Drivers");
        //eraseAllDriversBtn = new JButton("Erase All Drivers");
        //expectedNumberOfDriversField = new JTextField(10);
        //profileNameField = new JTextField(20);
        driversDetectedList = new JTextArea();
        automodeStatusLabel = new JLabel("Automode Status: Not Active");
        connectRFIDReaderCheck = new JCheckBox("Connect RFID Reader");
        //historicalEraseCheck = new JCheckBox("Historical Erase");
        //outputCurrentCheck = new JCheckBox("Output Current");
        exitBtn = new JButton("Exit");
        resultField = new JTextField();
        dataModulationCheck = new JCheckBox("10% Data Modulation");
        driversDetectedList = new JTextArea();
        //driversDetectedList.setFont(monospaceFont);
        driversDetectedList.setEditable(false);
        driversDetectedList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 18));  // Increase 14 to desired size
    }

    // ... (continue to Part 3)
    
    private void setupCustomComponents() {
        setTitle("RFID Driver Programming Utility");
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        JPanel contentPane = new JPanel(new BorderLayout(10, 10));
        contentPane.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        setContentPane(contentPane);

        createHeaderPanel();
        createTabPanel();
        createMainPanel();

        contentPane.add(headerPanel, BorderLayout.NORTH);
        contentPane.add(tabPanel, BorderLayout.WEST);
        contentPane.add(mainPanel, BorderLayout.CENTER);
    }

    private void createHeaderPanel() {
    headerPanel.setLayout(new BorderLayout());

    // Create a transparent panel for the logo
    JPanel logoPanel = new JPanel(new BorderLayout());
    logoPanel.setOpaque(false);
    loadLogo();
    logoPanel.add(logoLabel, BorderLayout.CENTER);
    logoPanel.setPreferredSize(new Dimension(150, 60)); // Adjust size as needed

    // Create a panel for the title with the blue background
    JPanel titlePanel = new JPanel(new BorderLayout());
    titlePanel.setBackground(new Color(0, 129, 204));
    titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
    titleLabel.setForeground(Color.WHITE);
    titleLabel.setHorizontalAlignment(JLabel.CENTER);
    titlePanel.add(titleLabel, BorderLayout.CENTER);

    // Configure the exit button
    exitBtn.setBackground(Color.ORANGE);
    exitBtn.addActionListener(this::exitButtonClicked);

    // Add components to the header
    headerPanel.add(logoPanel, BorderLayout.WEST);
    headerPanel.add(titlePanel, BorderLayout.CENTER);
    headerPanel.add(exitBtn, BorderLayout.EAST);
}
    
    private void createTabPanel() {
        tabPanel.setLayout(new BoxLayout(tabPanel, BoxLayout.Y_AXIS));
        tabPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 10));

        driverSettingsBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        //constantLightOutputBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        //driverDiagnosticsBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        tabPanel.add(driverSettingsBtn);
        tabPanel.add(Box.createVerticalStrut(10));
        //tabPanel.add(constantLightOutputBtn);
        tabPanel.add(Box.createVerticalStrut(10));
        //tabPanel.add(driverDiagnosticsBtn);

        // Disable inactive buttons
       // constantLightOutputBtn.setEnabled(false);
       // driverDiagnosticsBtn.setEnabled(false);
    }

    
    
    private void createMainPanel() {
        mainPanel.setLayout(new BorderLayout());

        createLeftPanel();
        createRightPanel();

        mainPanel.add(leftPanel, BorderLayout.WEST);
        mainPanel.add(rightPanel, BorderLayout.CENTER);
    }

    private void createLeftPanel() {
    leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));

    JPanel upperPanel = new JPanel(new GridBagLayout());
    GridBagConstraints gbc = new GridBagConstraints();
    gbc.anchor = GridBagConstraints.WEST;
    gbc.insets = new Insets(5, 5, 5, 5);
    gbc.gridx = 0;
    gbc.gridy = 0;

    upperPanel.add(new JLabel("Driver Model:"), gbc);
    gbc.gridy++;
    
    // Set the preferred size of the driverModelComboBox
    FontMetrics fm = driverModelComboBox.getFontMetrics(driverModelComboBox.getFont());
    int width = fm.charWidth('m') * 15; // Width for 15 characters
    int height = fm.getHeight();
    driverModelComboBox.setPreferredSize(new Dimension(width, height + 5)); // Add a little extra height
    upperPanel.add(driverModelComboBox, gbc);

    gbc.gridy++;
    upperPanel.add(new JLabel("Driver Output Current:"), gbc);
    gbc.gridy++;
    upperPanel.add(driverOutputCurrentField, gbc);

    gbc.gridy++;
    upperPanel.add(new JLabel("Vout Min:"), gbc);
    gbc.gridy++;
    upperPanel.add(voutMinField, gbc);

    gbc.gridy++;
    upperPanel.add(new JLabel("Vout Max:"), gbc);
    gbc.gridy++;
    upperPanel.add(voutMaxField, gbc);

    leftPanel.add(upperPanel);

    // Add a glue component to push the following components to the bottom
    leftPanel.add(Box.createVerticalGlue());

    // Create a panel for the RFID reader components
    JPanel rfidPanel = new JPanel(new GridBagLayout());
    gbc = new GridBagConstraints();
    gbc.anchor = GridBagConstraints.WEST;
    gbc.insets = new Insets(5, 5, 5, 5);
    gbc.gridx = 0;
    gbc.gridy = 0;
    
    dataModulationCheck.setSelected(true);  // Default to 10% modulation
    dataModulationCheck.setToolTipText("Select for 10% modulation, unselect for 100% modulation");
    rfidPanel.add(dataModulationCheck, gbc);

    gbc.gridy++;
    rfidPanel.add(connectRFIDReaderCheck, gbc);
    gbc.gridy++;
    rfidReaderInfoLabel.setPreferredSize(new Dimension(150, 20)); // Set preferred size
    rfidPanel.add(rfidReaderInfoLabel, gbc);

    leftPanel.add(rfidPanel);

    // Set preferred size for text fields
    Dimension fieldSize = new Dimension(width, height + 5); // Use the same width as the combo box
    driverOutputCurrentField.setPreferredSize(fieldSize);
    voutMinField.setPreferredSize(fieldSize);
    voutMaxField.setPreferredSize(fieldSize);
}
    
    private void createRightPanel() {
    rightPanel.setLayout(new BorderLayout());

    JPanel topRightPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    topRightPanel.add(enableProgrammingScreenBtn);
    //topRightPanel.add(new JLabel("Expected Number of Drivers:"));
    //topRightPanel.add(expectedNumberOfDriversField);

    rightPanel.add(topRightPanel, BorderLayout.NORTH);

    JPanel centerPanel = new JPanel(new BorderLayout());
    driversDetectedList.setBorder(BorderFactory.createTitledBorder("Drivers Detected List"));
    JScrollPane scrollPane = new JScrollPane(driversDetectedList);
    scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
    centerPanel.add(new JScrollPane(driversDetectedList), BorderLayout.CENTER);

    JPanel buttonPanel = new JPanel(new GridLayout(0, 1, 5, 5));
    buttonPanel.add(searchDriversBtn);
    buttonPanel.add(readSelectedDriversBtn);
    buttonPanel.add(writeAllDriversBtn);
    buttonPanel.add(startAutomodeBtn);
    buttonPanel.add(stopAutomodeBtn);
    buttonPanel.add(printWriteSummaryBtn);
    buttonPanel.add(changeFolderBtn);
    buttonPanel.add(automodeStatusLabel);

    centerPanel.add(buttonPanel, BorderLayout.EAST);
    rightPanel.add(centerPanel, BorderLayout.CENTER);

    JPanel bottomPanel = new JPanel(new GridBagLayout());
    GridBagConstraints gbc = new GridBagConstraints();
    gbc.gridx = 0;
    gbc.gridy = 0;
    gbc.anchor = GridBagConstraints.WEST;
    gbc.insets = new Insets(2, 2, 2, 2);

    //bottomPanel.add(new JLabel("Profile Name:"), gbc);

    gbc.gridx++;
    //bottomPanel.add(profileNameField, gbc);

    gbc.gridx++;
    //bottomPanel.add(saveProfileBtn, gbc);

    gbc.gridx++;
    //bottomPanel.add(loadProfileBtn, gbc);

    gbc.gridx = 0;
    gbc.gridy++;
    //bottomPanel.add(historicalEraseCheck, gbc);

    gbc.gridx++;
    //bottomPanel.add(outputCurrentCheck, gbc);

    gbc.gridx++;
    //bottomPanel.add(eraseSelectedDriversBtn, gbc);

    gbc.gridx++;
    //bottomPanel.add(eraseAllDriversBtn, gbc);

    rightPanel.add(bottomPanel, BorderLayout.SOUTH);
}

 
      
    private boolean showMfgDateCodeDialog(final int selectedIndex, final int current) {
        JDialog dialog = new JDialog(this, "Manufacturing Information", true);
        dialog.setLayout(new BorderLayout(10, 10));
        
        JPanel mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Date Code field
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(5, 5, 5, 5);
        mainPanel.add(new JLabel("Manufacturing Date (YYYYMMDD):"), gbc);

        dateCodeField = new JTextField(8);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(dateCodeField, gbc);

        // Use final array to store result since we need to access from lambda
        final boolean[] result = {false};

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");

        okButton.addActionListener(e -> {
            try {
                String dateCode = dateCodeField.getText().trim();
                if (dateCode.isEmpty()) {
                    throw new IllegalArgumentException("Date is required");
                }
                
                // Validate date format
                LocalDate.parse(dateCode, DateTimeFormatter.BASIC_ISO_DATE);
                
                // Store date code
                this.mfgDateCode = dateCode;
                this.mfgDateCodeForAutoMode = dateCode;
                result[0] = true;  // Set success flag
                dialog.dispose();

                // Only do configuration for Write All operation
                if (!isAutoModeRunning && writeAllDriversBtn.isSelected()) {
                	// Get current UID from the rfidCommunicator or loop context
                	driverModelManager.configureNLM0011(selectedIndex, current);
                	//driverModelManager.configureNLM0011(selectedIndex, current, mfgDateCodeForAutoMode);
                	//driverModelManager.configureNLM0011(uid, selectedIndex, current);
                    writeMfgDateCode();
                    JOptionPane.showMessageDialog(this, 
                        "Successfully configured all detected drivers.",
                        "Configuration Success", 
                        JOptionPane.INFORMATION_MESSAGE);
                }
                
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(dialog,
                    "Invalid date format. Use YYYYMMDD format.",
                    "Invalid Input", 
                    JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, 
                    "Error: " + ex.getMessage(),
                    "Configuration Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> {
            result[0] = false;  // Ensure false on cancel
            dialog.dispose();
        });

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        dialog.add(mainPanel, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        return result[0];  // Return whether OK was clicked
    }
    
    
    
        
    public void writeMfgDateCode() throws Exception {
        try {
            byte[] block08 = new byte[4];
            String fullDate = mfgDateCode.replaceAll("[^0-9]", "");
            
            if (fullDate.length() != 8) {
                throw new IllegalArgumentException("Date must be in YYYYMMDD format");
            }

            // Pack two digits per byte
            for (int i = 0; i < 8; i += 2) {
                int firstDigit = Character.getNumericValue(fullDate.charAt(i));
                int secondDigit = Character.getNumericValue(fullDate.charAt(i + 1));
                block08[i/2] = (byte)((firstDigit << 4) | secondDigit);
            }
                
            NLM0011Logger.debug(String.format("Writing Block 08 - Raw data: 0x%s",
                bytesToHex(block08)));
                        
            rfidCommunicator.writeSingleBlock((byte)0x08, block08);
            
        } catch (Exception e) {
            NLM0011Logger.error("Failed to write manufacturing info", e);
            throw new RuntimeException("Failed to write manufacturing info: " + e.getMessage());
        }
    }
   
   
      
    
    private void setupPrintSaveDialog() {
        JDialog printDialog = new JDialog(this, "Save/Print Configuration Data", true);
        printDialog.setLayout(new BorderLayout(10, 10));

        // Keep table model for save functionality
        String[] columnNames = {"UID", "Model", "Version", "Current (mA)", 
            "Duty Cycle", "Freq (kHz)", "Mfg Date", "Status"};
        DefaultTableModel model = new DefaultTableModel(columnNames, 0);
        
        // Parse data for table
        String[] lines = driversDetectedList.getText().split("\n");
        for (String line : lines) {
            if (line.startsWith("E005B")) {
                String[] parts = line.trim().split("\\s+");
                Object[] rowData = {
                    parts[0], parts[1], parts[2], parts[3].replace("mA", ""),   
                    parts[4], parts[5], parts[6], 
                    parts.length > 7 ? parts[7] : ""  
                };
                model.addRow(rowData);
            }
        }
        
        JTable table = new JTable(model);

        // Create monospaced preview and print area
        JTextArea previewArea = new JTextArea(20, 80);
        previewArea.setFont(monospaceFont);
        previewArea.setEditable(false);
        previewArea.setText(driversDetectedList.getText());
        JScrollPane scrollPane = new JScrollPane(previewArea);

        // Create header panel matching monospace format
        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        JLabel titleLabel = new JLabel("Driver Configuration Data", JLabel.CENTER);
        //JLabel dateLabel = new JLabel("Date: " + dateFormat.format(new Date()) + 
                      //               "                Total Drivers: " + totalDrivers,
                      //               JLabel.CENTER);
        JLabel dateLabel = new JLabel(String.format("Date: %-25s Total Drivers: %d    Successful Writes: %d",
        	    dateFormat.format(new Date()),
        	    totalDrivers,
        	    successCount),
        	    JLabel.CENTER); 
        
        headerPanel.add(titleLabel);
        headerPanel.add(dateLabel);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton("Save");
        JButton printButton = new JButton("Print");
        JButton closeButton = new JButton("Close");

        saveButton.addActionListener(e -> saveTableData(table));
        printButton.addActionListener(e -> printMonospaceContent(previewArea, headerPanel));
        closeButton.addActionListener(e -> printDialog.dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(printButton);
        buttonPanel.add(closeButton);

        printDialog.add(scrollPane, BorderLayout.CENTER);
        printDialog.add(buttonPanel, BorderLayout.SOUTH);

        printDialog.pack();
        printDialog.setLocationRelativeTo(this);
        printDialog.setVisible(true);
    } 
    
    
      
    
    
    
    private void saveTableData(JTable table) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Configuration Data");
        
        fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Text Files (*.txt)", "txt"));
        fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "CSV Files (*.csv)", "csv"));
        
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        fileChooser.setSelectedFile(new File("driver_config_" + timestamp + ".txt"));
        
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
                // Use the formatted text directly from driversDetectedList
                writer.write(driversDetectedList.getText());
                JOptionPane.showMessageDialog(this,
                    "Configuration data saved successfully to:\n" + file.getAbsolutePath(),
                    "Save Successful",
                    JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error saving file: " + ex.getMessage(),
                    "Save Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    
      

    
    private void printMonospaceContent(JTextArea textArea, JPanel headerPanel) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            
            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            
            // Print header
            headerPanel.print(graphics);
            double headerHeight = headerPanel.getPreferredSize().getHeight();
            
            // Print monospace content with smaller font
            g2d.translate(0, headerHeight + 20);
            Font printFont = new Font(Font.MONOSPACED, Font.PLAIN, 10);  // Smaller font just for printing
            g2d.setFont(printFont);
            String[] lines = textArea.getText().split("\n");
            int y = g2d.getFontMetrics().getHeight();
            for (String line : lines) {
                g2d.drawString(line, 10, y);
                y += g2d.getFontMetrics().getHeight();
            }
            
            return Printable.PAGE_EXISTS;
        });
        
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error printing: " + ex.getMessage(),
                    "Print Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    } 
    
    
    
    
    
    
    private void saveConfigurationData(String content) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Configuration Data");
        
        // Add file filters
        fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Text Files (*.txt)", "txt"));
        fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "CSV Files (*.csv)", "csv"));
        
        // Default filename with timestamp
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        fileChooser.setSelectedFile(new File("driver_config_" + timestamp + ".txt"));
        
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            
            // Add extension if not present
            String extension = fileChooser.getFileFilter().getDescription().contains("CSV") 
                ? ".csv" : ".txt";
            if (!file.getName().toLowerCase().endsWith(extension)) {
                file = new File(file.getAbsolutePath() + extension);
            }
            
            try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
                if (extension.equals(".csv")) {
                    writer.write(convertToCSV(content));
                } else {
                    writer.write(content);
                }
                JOptionPane.showMessageDialog(this,
                    "Configuration data saved successfully to:\n" + file.getAbsolutePath(),
                    "Save Successful",
                    JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error saving file: " + ex.getMessage(),
                    "Save Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    
    private void printConfigurationData(String content) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g2d.setFont(DATA_FONT);
            String[] lines = content.split("\n");
            int y = 14;
            for (String line : lines) {
                g2d.drawString(line, 10, y);
                y += 14;
            }
            return Printable.PAGE_EXISTS;
        });
        
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error printing: " + ex.getMessage(),
                    "Print Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    
    private String convertToCSV(String content) {
        StringBuilder csv = new StringBuilder();
        String[] lines = content.split("\n");
        
        // Add header with date and total
        csv.append("\"").append(lines[0].trim()).append("\"\n");
        csv.append("\"").append(lines[1].trim()).append("\"\n\n");
        
        // Process data lines
        boolean isHeader = true;
        for (String line : lines) {
            if (line.trim().isEmpty() || line.contains("--")) continue;
            
            if (isHeader) {
                String[] headers = line.trim().split("\\s+");
                csv.append(String.join(",", headers)).append("\n");
                isHeader = false;
            } else {
                String[] fields = line.trim().split("\\s+");
                if (fields.length >= 8) {
                    csv.append(String.join(",", fields)).append("\n");
                }
            }
        }
        return csv.toString();
    }
    
   
       
        
    private void setupButtonLogic() {
        connectRFIDReaderCheck.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                boolean isConnected = connectRFIDReaderCheck.isSelected();
                if (isConnected) {
                    try {
                        rfidCommunicator.openUSBPort();
                        enableProgrammingScreenBtn.setEnabled(true);
                        rfidReaderInfoLabel.setText("RFID Reader Connected");
                    } catch (Exception ex) {
                        connectRFIDReaderCheck.setSelected(false);
                        JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this, 
                            "Failed to connect to RFID reader: " + ex.getMessage(), 
                            "Connection Error", 
                            JOptionPane.ERROR_MESSAGE);
                    }
                } else {
                    rfidCommunicator.closeConnection();
                    enableProgrammingScreenBtn.setEnabled(false);
                    enableProgrammingScreenBtn.setSelected(false);
                    setRightPanelEnabled(false);
                    rfidReaderInfoLabel.setText("");
                }
            }
        });

        dataModulationCheck.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (rfidCommunicator != null && rfidCommunicator.isReaderConnected()) {
                    try {
                        rfidCommunicator.setDataModulation(dataModulationCheck.isSelected());
                        rfidCommunicator.configureReader();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this,
                            "Error setting modulation: " + ex.getMessage(),
                            "Configuration Error",
                            JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        });

        startAutomodeBtn.addActionListener(e -> {
            if (!isAutoModeRunning) {
                try {
                    String currentStr = driverOutputCurrentField.getText().replaceAll("[^0-9]", "");
                    if (currentStr.isEmpty()) {
                        throw new IllegalArgumentException("Please enter a valid current value");
                    }
                    final boolean[] dialogResult = {false};  // Track dialog completion
                    JDialog dialog = new JDialog(this, "Manufacturing Information", true);
                    dialog.setLayout(new BorderLayout(10, 10));
                    
                    JPanel mainPanel = new JPanel(new GridBagLayout());
                    GridBagConstraints gbc = new GridBagConstraints();
                    mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

                    // Date Code field
                    gbc.gridx = 0; gbc.gridy = 0;
                    gbc.anchor = GridBagConstraints.WEST;
                    gbc.insets = new Insets(5, 5, 5, 5);
                    mainPanel.add(new JLabel("Manufacturing Date (YYYYMMDD):"), gbc);

                    dateCodeField = new JTextField(8);
                    gbc.gridx = 1;
                    gbc.fill = GridBagConstraints.HORIZONTAL;
                    mainPanel.add(dateCodeField, gbc);

                    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
                    JButton okButton = new JButton("OK");
                    JButton cancelButton = new JButton("Cancel");

                    okButton.addActionListener(event -> {
                        try {
                            String dateCode = dateCodeField.getText().trim();
                            if (dateCode.isEmpty()) {
                                throw new IllegalArgumentException("Date is required");
                            }
                            LocalDate.parse(dateCode, DateTimeFormatter.BASIC_ISO_DATE);
                            mfgDateCode = dateCode;
                            mfgDateCodeForAutoMode = dateCode;
                            dialogResult[0] = true;  // Mark successful completion
                            dialog.dispose();
                        } catch (DateTimeParseException ex) {
                            JOptionPane.showMessageDialog(dialog,
                                "Invalid date format. Use YYYYMMDD format.",
                                "Invalid Input", 
                                JOptionPane.WARNING_MESSAGE);
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(dialog, 
                                "Error: " + ex.getMessage(),
                                "Configuration Error", 
                                JOptionPane.ERROR_MESSAGE);
                        }
                    });

                    cancelButton.addActionListener(event -> {
                        dialogResult[0] = false;
                        dialog.dispose();
                    });

                    buttonPanel.add(okButton);
                    buttonPanel.add(cancelButton);
                    dialog.add(mainPanel, BorderLayout.CENTER);
                    dialog.add(buttonPanel, BorderLayout.SOUTH);
                    dialog.pack();
                    dialog.setLocationRelativeTo(this);
                    dialog.setVisible(true);  // Show dialog and wait

                    // Only start Auto Mode if dialog completed successfully
                    if (dialogResult[0]) {
                        startAutoMode();
                    }

                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this,
                        "Error starting auto mode: " + ex.getMessage(),
                        "Auto Mode Error", 
                        JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        
       

        stopAutomodeBtn.addActionListener(e -> stopAutoMode());

        //readSelectedDriversBtn.addActionListener(new ActionListener() {
        //    @Override
        //    public void actionPerformed(ActionEvent e) {
                //readSelectedDriverss();// old code before adding detailed and summary read pop up
       
        //New code with added Detailed and Summary Read Pop Up
        readSelectedDriversBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Create custom dialog
                JDialog optionDialog = new JDialog(RFIDDriverProgrammingUtility.this, "Select Read Mode", true);
                optionDialog.setLayout(new BorderLayout(10, 10));
                
                // Create panel for buttons
                JPanel buttonPanel = new JPanel(new GridLayout(2, 1, 5, 5));
                buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
                
                JButton summaryButton = new JButton("Summary Read");
                JButton detailedButton = new JButton("Detailed Read");
                
                // Add tooltips
                summaryButton.setToolTipText("Read basic driver information in table format");
                detailedButton.setToolTipText("Read detailed driver information including CLO and operating data");
                
                // Add action listeners
                summaryButton.addActionListener(event -> {
                    optionDialog.dispose();
                    readSelectedDriversSummary();
                });
                
                detailedButton.addActionListener(event -> {
                    optionDialog.dispose();
                    readSelectedDriversDetailed();
                });
                
                // Add buttons to panel
                buttonPanel.add(summaryButton);
                buttonPanel.add(detailedButton);
                
                // Add description label
                JLabel descLabel = new JLabel("<html><center>Choose read mode:<br><br>" +
                    "Summary: Basic driver information in table format<br>" +
                    "Detailed: Full driver information including CLO and operating data</center></html>");
                descLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
                descLabel.setHorizontalAlignment(JLabel.CENTER);
                
                optionDialog.add(descLabel, BorderLayout.NORTH);
                optionDialog.add(buttonPanel, BorderLayout.CENTER);
                
                // Size and position dialog
                optionDialog.pack();
                optionDialog.setLocationRelativeTo(RFIDDriverProgrammingUtility.this);
                optionDialog.setVisible(true);
            }
        });
                
           


        writeAllDriversBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Simply call writeAllDrivers() which has all the logic
                writeAllDrivers();
            }
        });
        
      

        driverOutputCurrentField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                try {
                    String currentStr = driverOutputCurrentField.getText().replaceAll("[^0-9]", "");
                    int selectedIndex = driverModelComboBox.getSelectedIndex();
                    driverModelManager.validateCurrentInput(currentStr, selectedIndex);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this, 
                        ex.getMessage(), 
                        "Invalid Input", 
                        JOptionPane.ERROR_MESSAGE);
                    driverOutputCurrentField.setText("");
                }
            }
        });

        enableProgrammingScreenBtn.addActionListener(e -> {
            boolean isActive = enableProgrammingScreenBtn.isSelected();
            setRightPanelEnabled(isActive);
            setLeftPanelEnabled(!isActive);
            updateEnableProgrammingScreenButton();
        });

        driverModelComboBox.addActionListener(e -> updateDriverInfo());

       
        
        searchDriversBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!connectRFIDReaderCheck.isSelected()) {
                    JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this, 
                        "Please connect the RFID reader first.", 
                        "Reader Not Connected", 
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }

                searchDriversBtn.setEnabled(false);
                driversDetectedList.setText("Searching for drivers...");

                SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
                    @Override
                    protected String doInBackground() throws Exception {
                        if (!rfidCommunicator.isReaderConnected()) {
                            throw new Exception("RFID reader is not connected. Please check the connection.");
                        }
                        rfidCommunicator.performRFReset();
                        return rfidCommunicator.performInventory();
                    }

                    @Override
                    protected void done() {
                        try {
                            String result = get();
                            driversDetectedList.setText(result);

                            // Count the number of detected drivers
                            int count = 0;
                            String[] lines = result.split("\n"); // Split result into lines
                            for (String line : lines) {
                                if (line.startsWith("UID:")) { // Adjust based on your tag format
                                    count++;
                                }
                            }

                            // Conditional pop-up message based on result
                            if (result.startsWith("No Drivers Detected") || result.startsWith("Invalid Drivers Detected")) {
                                JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this, 
                                    result, 
                                    "Inventory Message", 
                                    JOptionPane.WARNING_MESSAGE);
                            } else {
                                JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this, 
                                    String.format("Inventory completed successfully - %d Drivers Detected", count), 
                                    "Inventory Success", 
                                    JOptionPane.INFORMATION_MESSAGE);
                            }
                        } catch (Exception ex) {
                            driversDetectedList.setText("Error performing inventory");
                            JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this, 
                                "Error performing inventory: " + ex.getMessage(), 
                                "Inventory Error", 
                                JOptionPane.ERROR_MESSAGE);
                        } finally {
                            searchDriversBtn.setEnabled(true);
                        }
                    }
                };

                worker.execute();
            }  
               
        });
        
        printWriteSummaryBtn.addActionListener(e -> {
            if (driversDetectedList.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "No configuration data to save/print.",
                    "No Data",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            setupPrintSaveDialog();
            
            
            }); 
        
        changeFolderBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                archiveManager.changeArchiveLocation();
            }
            
        });
        
        
    } 
    
         
    
    private void setRightPanelEnabled(boolean enabled) {
    // Enable/disable specific components
    driversDetectedList.setEnabled(enabled);
    searchDriversBtn.setEnabled(enabled);
    readSelectedDriversBtn.setEnabled(enabled);
    writeAllDriversBtn.setEnabled(enabled);
    startAutomodeBtn.setEnabled(enabled);
    stopAutomodeBtn.setEnabled(enabled);
    printWriteSummaryBtn.setEnabled(enabled);
    changeFolderBtn.setEnabled(enabled);
    automodeStatusLabel.setEnabled(enabled);
    //saveProfileBtn.setEnabled(enabled);
    //loadProfileBtn.setEnabled(enabled);
    //historicalEraseCheck.setEnabled(enabled);
    //outputCurrentCheck.setEnabled(enabled);
    //profileNameField.setEnabled(enabled);
    //expectedNumberOfDriversField.setEnabled(enabled);
    
    // Add these two lines to control the erase buttons
    //eraseSelectedDriversBtn.setEnabled(enabled);
    //eraseAllDriversBtn.setEnabled(enabled);

    // If disabled, reset some components
    if (!enabled) {
        driversDetectedList.setText("");
        //profileNameField.setText("");
        //expectedNumberOfDriversField.setText("");
        //historicalEraseCheck.setSelected(false);
        //outputCurrentCheck.setSelected(false);
        automodeStatusLabel.setText("Automode Status: Not Active");
        stopAutoMode();
    }
}


    private void setLeftPanelEnabled(boolean enabled) {
        driverModelComboBox.setEnabled(enabled);
        driverOutputCurrentField.setEnabled(enabled);
        voutMinField.setEnabled(enabled);
        voutMaxField.setEnabled(enabled);
    }

   // **
 //* Loads the logo image for the application.
 //* This method attempts to load an image file from the resources folder
 //* and set it as the icon for the logoLabel. If the image cannot be loaded,
 //* it sets a text placeholder instead.
 
       
    
    private void loadLogo() {
        try {
            // Get project root directory
            String projectPath = System.getProperty("user.dir");
            File logoFile = new File(projectPath + File.separator + "resources" + File.separator + "company_logo.png");
            
            System.out.println("Attempting to load logo from: " + logoFile.getAbsolutePath());
            
            if (logoFile.exists()) {
                ImageIcon icon = new ImageIcon(logoFile.getAbsolutePath());
                Image img = icon.getImage().getScaledInstance(130, 50, Image.SCALE_SMOOTH);
                logoLabel.setIcon(new ImageIcon(img));
                System.out.println("Logo loaded successfully");
            } else {
                System.out.println("Logo file not found at: " + logoFile.getAbsolutePath());
                logoLabel.setText("CDI Logo");
            }
        } catch (Exception e) {
            System.out.println("Error loading logo: " + e.getMessage());
            e.printStackTrace();
            logoLabel.setText("CDI Logo");
        }
    }

    private void updateEnableProgrammingScreenButton() {
    if (enableProgrammingScreenBtn.isSelected()) {
        enableProgrammingScreenBtn.setText("Disable Programming Screen");
        enableProgrammingScreenBtn.setBackground(new Color(0, 255, 0)); // Bright green
        enableProgrammingScreenBtn.setForeground(Color.BLACK);
    } else {
        enableProgrammingScreenBtn.setText("Enable Programming Screen");
        enableProgrammingScreenBtn.setBackground(UIManager.getColor("Button.background"));
        enableProgrammingScreenBtn.setForeground(UIManager.getColor("Button.foreground"));
    }
    enableProgrammingScreenBtn.setContentAreaFilled(false);
    enableProgrammingScreenBtn.setOpaque(true);
}

    private void exitButtonClicked(ActionEvent e) {
    if (enableProgrammingScreenBtn.isSelected()) {
        int result = JOptionPane.showConfirmDialog(this,
                "The Programming Screen is still active. Exiting now will cause you to lose any unsaved data.\n" +
                "Are you sure you want to exit? Please save your profile first if needed.",
                "Confirm Exit",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            System.exit(0);
        }
        // If CANCEL_OPTION, do nothing and return to the program
    } else {
        // If Programming Screen is not active, exit without warning
        System.exit(0);
    }
}

    // ... (continue to Part 6)
    
   

    private void loadDriverModels() {
        if (driverModelComboBox == null || driverModelManager == null) {
            System.err.println("Driver model combo box or manager is not initialized");
            return;
        }
        
        System.out.println("Starting to load driver models...");
        driverModelComboBox.removeAllItems();
        List<DriverModel> models = driverModelManager.getDriverModels();
        System.out.println("Retrieved " + models.size() + " models from DriverModelManager");
        
        if (models.isEmpty()) {
            System.out.println("No driver models available.");
            JOptionPane.showMessageDialog(this, 
                "No driver models available. Please check the CSV file.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
        } else {
            for (DriverModel model : models) {
                driverModelComboBox.addItem(model.getModelNumber());
                System.out.println("Added model to combo box: " + model.getModelNumber());
            }
            if (driverModelComboBox.getItemCount() > 0) {
                driverModelComboBox.setSelectedIndex(0);
                updateDriverInfo();
                System.out.println("Set initial selection and updated driver info");
            }
        }
        System.out.println("Finished loading driver models. Combo box item count: " + driverModelComboBox.getItemCount());
    }

    private void updateDriverInfo() {
        int selectedIndex = driverModelComboBox.getSelectedIndex();
        if (selectedIndex >= 0) {
            DriverModel selectedModel = driverModelManager.getDriverModels().get(selectedIndex);
            driverOutputCurrentField.setText(selectedModel.getMaxCurrent() + " mA");
            // Update other fields as necessary
        }
    }
    
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            RFIDDriverProgrammingUtility frame = new RFIDDriverProgrammingUtility();
            frame.setVisible(true);
        });
    }

    // Additional utility methods can be added here as needed

    private void saveProfile() {
        // Implement profile saving logic
        JOptionPane.showMessageDialog(this, "Profile saved successfully!");
    }

    private void loadProfile() {
        // Implement profile loading logic
        JOptionPane.showMessageDialog(this, "Profile loaded successfully!");
    }

   
    
    private void searchDrivers() {
        if (!connectRFIDReaderCheck.isSelected()) {
            JOptionPane.showMessageDialog(this, 
                "Please connect the RFID reader first.", 
                "Reader Not Connected", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        searchDriversBtn.setEnabled(false);
        driversDetectedList.setText("Searching for drivers...");
        
        SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                rfidCommunicator.configureReader();  // Add this line here
                if (!rfidCommunicator.isReaderConnected()) {
                    throw new Exception("RFID reader is not connected. Please check the connection.");
                }
                // Perform RF reset before inventory
                rfidCommunicator.performRFReset();
                return rfidCommunicator.performInventory();
            }
            // ... rest of the SwingWorker implementation ...
        };
        
        worker.execute();
    }

    private List<String> getSelectedUIDs1() {
        List<String> selectedUIDs = new ArrayList<>();
        String selectedText = driversDetectedList.getSelectedText();
        if (selectedText != null && !selectedText.isEmpty()) {
            String[] lines = selectedText.split("\n");
            for (String line : lines) {
                if (line.startsWith("UID: ")) {
                    selectedUIDs.add(line.substring(5).trim());
                }
            }
        }
        if (selectedUIDs.isEmpty()) {
            // If no UIDs are selected, return all detected UIDs
            return rfidCommunicator.getDetectedUIDs();
        }
        return selectedUIDs;
    }  
    
    
      
       
    
    //Latest code 02/15/2025
   private void readSelectedDriversSummary() {
        try {
            totalDrivers = 0;
            updateDriverDisplayTableRead();

            List<String> selectedUIDs = rfidCommunicator.getDetectedUIDs();
            if (selectedUIDs.isEmpty()) {
                JOptionPane.showMessageDialog(this, 
                    "No UIDs detected. Please run inventory first.",
                    "Read Error", 
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
           
            for (String uid : selectedUIDs) {
                try {
                    // Read all blocks using verification's approach
                    byte[] readPWM = rfidCommunicator.readSingleBlock(uid, (byte)0x0B);
                    byte[] readDuty = rfidCommunicator.readSingleBlock(uid, (byte)0x00);
                    byte[] readMfg = rfidCommunicator.readSingleBlock(uid, (byte)0x08);

                 // First print raw bytes
                    System.out.println(String.format("Raw PWM bytes: [3]=%02X [2]=%02X [1]=%02X [0]=%02X", 
                        readPWM[3], readPWM[2], readPWM[1], readPWM[0]));

                    
                    
                    
                    // Read model blocks
                    StringBuilder modelNumber = new StringBuilder();
                    for (byte block = 0x04; block <= 0x06; block++) {
                        byte[] currentBlock = rfidCommunicator.readSingleBlock(uid, block);
                        for (int i = 3; i >= 0; i--) {
                            if (currentBlock[i] != 0) {
                                modelNumber.append((char)currentBlock[i]);
                            }
                        }
                    }

                    // Read version
                    byte[] block07 = rfidCommunicator.readSingleBlock(uid, (byte)0x07);
                    String version = String.format("%c%c%c",
                        (char)block07[3],  // Version letter
                        (char)block07[2],  // Decimal point
                        (char)block07[1]); // Version number

                    // Calculate PWM frequency from period (using correct byte order)
                    //int pwmPeriod = ((readPWM[2] & 0xFF) << 8) | (readPWM[3] & 0xFF);
                    //double pwmFrequency = 27120000.0 / pwmPeriod;
                 // Corrected PWM frequency calculation
                    //int pwmPeriod = ((readPWM[0] & 0xFF) << 8) | (readPWM[1] & 0xFF);
                    int pwmPeriod = ((readPWM[0] & 0xFF) << 8) | (readPWM[1] & 0xFF);
                    System.out.println("Calculated period: " + pwmPeriod);
                    double pwmFrequency = 27120000.0 / pwmPeriod;
                    System.out.println("Calculated frequency: " + pwmFrequency);
                    
                    
                    // Get duty value using verification's byte order
                    int dutyValue = ((readDuty[0] & 0xFF) << 8) | (readDuty[1] & 0xFF);
                    double currentDutyCycle = (dutyValue * 100.0) / pwmPeriod;

                    // Find matching model from tag's model number
                    String modelFromTag = modelNumber.toString();
                    DriverModel matchingModel = null;
                    for (DriverModel driverModel : driverModelManager.getDriverModels()) {
                        if (driverModel.getModelNumber().equals(modelFromTag)) {
                            matchingModel = driverModel;
                            break;
                        }
                    }

                    // Calculate current using linear scaling from duty cycle and model's max current
                    int current;
                    if (matchingModel != null) {
                        // Linear scaling: current = (duty cycle percentage / 100) * max current
                        current = (int)((currentDutyCycle / 100.0) * matchingModel.getMaxCurrent());
                    } else {
                        current = 0;
                        NLM0011Logger.warning("No matching model found for: " + modelFromTag);
                    }

                    // Format manufacturing date
                    String mfgDate = String.format("%02X%02X%02X%02X", 
                        readMfg[0], readMfg[1], readMfg[2], readMfg[3]);

                    totalDrivers++;
                    addTableEntryRead(uid, 
                        modelNumber.length() > 0 ? modelNumber.toString() : "No Model Loaded",
                        version.matches("[A-Z]\\.[0-9]") ? version : "No Version Loaded",
                        current, currentDutyCycle, 
                        pwmFrequency/1000.0,
                        mfgDate);

                } catch (Exception e) {
                    NLM0011Logger.error("Error reading data for UID: " + uid, e);
                }
            }

        } catch (Exception ex) {
            NLM0011Logger.error("Read operation error", ex);
            JOptionPane.showMessageDialog(this,
                "Error during read operation: " + ex.getMessage(),
                "Read Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    //Temporary old code. with pop raw data
    private void readSelectedDriversDetailed() {
        JDialog statusDialog = createStatusDialog("Reading Driver Data");
        JTextArea statusArea = (JTextArea) ((JScrollPane) statusDialog.getContentPane().getComponent(0)).getViewport().getView();
        
        SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() throws Exception {
                publish("Starting read operation...");
                if (!rfidCommunicator.isReaderConnected()) {
                    throw new Exception("RFID reader is not connected.");
                }

                List<String> selectedUIDs = getSelectedUIDs();
                if (selectedUIDs.isEmpty()) {
                    throw new Exception("No UIDs selected. Please select at least one driver to read.");
                }

                for (String uid : selectedUIDs) {
                    publish("Reading data for UID: " + uid);
                    
                    try {
                        // Read blocks specifically for this UID
                        byte[] block0B = rfidCommunicator.readSingleBlock(uid, (byte) 0x0B);
                        byte[] block00 = rfidCommunicator.readSingleBlock(uid, (byte) 0x00);
                        byte[] block0A = rfidCommunicator.readSingleBlock(uid, (byte) 0x0A);
                        byte[] block09 = rfidCommunicator.readSingleBlock(uid, (byte) 0x09);
                        // Add manufacturing date block read
                        byte[] block08 = rfidCommunicator.readSingleBlock(uid, (byte) 0x08);
                        
                        // Process and publish results for this specific UID
                        // Update to include block08
                        String resultString = processReadResults(uid, block0B, block00, block0A, block09);
                        publish(resultString);
                        publish(""); // Add blank line between results
                    } catch (Exception e) {
                        publish("Error reading UID " + uid + ": " + e.getMessage());
                    }
                }
                return null;
            }

            @Override
            protected void process(List<String> chunks) {
                for (String chunk : chunks) {
                    statusArea.append(chunk + "\n");
                }
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusArea.append("Read operation completed.\n");
                } catch (Exception e) {
                    statusArea.append("Error during read operation: " + e.getMessage() + "\n");
                    e.printStackTrace();
                }
                statusDialog.pack();
            }
        };
        
        worker.execute();
        statusDialog.setVisible(true);
    } 
    
    
    //temp old code with pop up raw data
    private String processReadResults(String uid, byte[] block0B, byte[] block00, 
    	    byte[] block0A, byte[] block09) {
    	        
    	    int pwmPeriod = ((block0B[0] & 0xFF) << 8) | (block0B[1] & 0xFF);
    	    int dutyCycleMax = ((block00[0] & 0xFF) << 8) | (block00[1] & 0xFF);
    	    
    	    System.out.println(String.format("Debug - PWM bytes: 0x%02X%02X (MSB:LSB)", 
    	        block0B[0], block0B[1]));
    	    System.out.println(String.format("Debug - PWM value: 0x%04X (%d)", 
    	        pwmPeriod, pwmPeriod));
    	    
    	    double pwmFrequency = 27120000.0 / pwmPeriod;
    	    double currentDutyCycle = (dutyCycleMax * 100.0) / pwmPeriod; 
    	    
    	    StringBuilder result = new StringBuilder();
    	    
    	    // Base PWM and duty cycle information
    	    result.append(String.format(
    	        "UID: %s\n" +
    	        "Block 0B (PWM Period):\n" +
    	        "  - Raw Data: 0x%02X%02X%02X%02X\n" +
    	        "  - PWM Period: %d clock cycles (0x%04X)\n" +
    	        "  - PWM Frequency: %.2f Hz\n" +
    	        "Block 00 (Duty Cycle):\n" +
    	        "  - Raw Data: 0x%02X%02X%02X%02X\n" +
    	        "  - Duty Cycle Value: %d (0x%04X)\n" +
    	        "  - Current Duty Cycle: %.2f%%",
    	        uid,
    	        block0B[0], block0B[1], block0B[2], block0B[3],
    	        pwmPeriod, pwmPeriod,
    	        pwmFrequency,
    	        block00[0], block00[1], block00[2], block00[3],
    	        dutyCycleMax, dutyCycleMax,
    	        currentDutyCycle
    	    ));
    	    
    	    // Operating time information
    	    try {
    	        NLM0011OperatingTime opTime = new NLM0011OperatingTime(block0A);
    	        result.append(String.format("\nBlock 0A (Operating Time):\n" +
    	            "  - Raw Data: 0x%02X%02X%02X%02X\n" +
    	            "  - Raw Counter: %d\n" +
    	            "  - Total Hours: %d\n" +
    	            "  - Formatted: %s",
    	            block0A[0], block0A[1], block0A[2], block0A[3],
    	            opTime.getRawCounterValue(),
    	            opTime.getOperatingHours(),
    	            opTime.getFormattedTime()
    	        ));
    	    } catch (NLM0011ErrorCode e) {
    	        result.append(String.format("\nBlock 0A (Operating Time):\n" +
    	            "  - Raw Data: 0x%02X%02X%02X%02X\n" +
    	            "  - Error: %s",
    	            block0A[0], block0A[1], block0A[2], block0A[3],
    	            e.getMessage()
    	        ));
    	    }

    	    // On/Off count information
    	    try {
    	        NLM0011OnOffCount onOffCount = new NLM0011OnOffCount(block09);
    	        result.append(String.format("\nBlock 09 (On/Off Count):\n" +
    	            "  - Raw Data: 0x%02X%02X%02X%02X\n" +
    	            "  - Power Cycles: %d\n" +
    	            "  - Last Switch Off: %s",
    	            block09[0], block09[1], block09[2], block09[3],
    	            onOffCount.getOnOffCount(),
    	            onOffCount.getFormattedSwitchOffTime()
    	        ));
    	    } catch (NLM0011ErrorCode e) {
    	        result.append(String.format("\nBlock 09 (On/Off Count):\n" +
    	            "  - Raw Data: 0x%02X%02X%02X%02X\n" +
    	            "  - Error: %s",
    	            block09[0], block09[1], block09[2], block09[3],
    	            e.getMessage()
    	        ));
    	    }

    	    // Manufacturing Date and Memo information
    	    try {
    	        byte[] block08 = rfidCommunicator.readSingleBlock(uid, (byte)0x08);
    	        
    	        result.append(String.format("\nBlock 08 (Manufacturing Info):\n" +
    	            "  - Raw Data: 0x%02X%02X%02X%02X\n",
    	            block08[0], block08[1], block08[2], block08[3]));
    	        
    	        if (!isEmptyBlock(block08)) {
    	            StringBuilder dateStr = new StringBuilder();
    	            for (byte b : block08) {
    	                dateStr.append((b >> 4) & 0x0F);  // First digit
    	                dateStr.append(b & 0x0F);         // Second digit
    	            }
    	            
    	            try {
    	                LocalDate mfgDate = LocalDate.parse(dateStr.toString(), 
    	                    DateTimeFormatter.BASIC_ISO_DATE);
    	                result.append(String.format("  - Manufacturing Date: %s",
    	                    mfgDate.format(DateTimeFormatter.ISO_LOCAL_DATE)));
    	            } catch (Exception e) {
    	                result.append("  - Manufacturing Date: Invalid format in device");
    	                NLM0011Logger.warning("Invalid manufacturing date format in block 08: " + 
    	                    bytesToHex(block08));
    	            }
    	        } else {
    	            result.append("  - Manufacturing Date: Not programmed");
    	        }
    	    } catch (Exception e) {
    	        result.append("\nBlock 08 (Manufacturing Info):\n" +
    	            "  - Error reading manufacturing information: " + e.getMessage());
    	        NLM0011Logger.error("Failed to read manufacturing information block", e);
    	    }
    	    
    	    // CLO table information
    	    try {
    	        NLM0011CLOTable cloTable = rfidCommunicator.readCLOTable(uid);
    	        result.append("\n\n=== CLO Table Configuration ===\n");
    	        result.append(cloTable.getFormattedSummary());
    	    } catch (Exception e) {
    	        result.append("\nError reading CLO table: " + e.getMessage());
    	        System.err.println("CLO table read error: " + e.getMessage());
    	        e.printStackTrace();
    	    }
    	    
    	    // Model and Version - MODIFIED SECTION
    	    try {
    	        StringBuilder modelNumber = new StringBuilder();
    	        
    	        // Read and process all three model blocks
    	        for (byte block = 0x04; block <= 0x06; block++) {
    	            byte[] currentBlock = rfidCommunicator.readSingleBlock(uid, block);
    	            for (int i = 3; i >= 0; i--) {
    	                if (currentBlock[i] != 0) {
    	                    modelNumber.append((char)currentBlock[i]);
    	                }
    	            }
    	        }

    	        // Read version block
    	        byte[] block07 = rfidCommunicator.readSingleBlock(uid, (byte)0x07);
    	        
    	        String version = String.format("%c%c%c", 
    	            (char)block07[3],  // Version letter (C)
    	            (char)block07[2],  // Decimal point (.)
    	            (char)block07[1]); // Version number (5)
    	            
    	        result.append("\n\n=== Model Information ===\n");
    	        result.append(String.format(
    	            "  - Model Number: %s\n" +
    	            "  - Version: %s",
    	            modelNumber.length() > 0 ? modelNumber.toString() : "No Model Loaded",
    	            version.matches("[A-Z]\\.[0-9]") ? version : "No Version Loaded"
    	        ));
    	        
    	    } catch (Exception e) {
    	        result.append("\n\n=== Model Information ===\n");
    	        result.append("  - Error reading model/version: ").append(e.getMessage());
    	    }

    	    return result.toString();
    	}
    	    

    
    
    
    
    

    private boolean isEmptyBlock(byte[] block) {
        if (block == null || block.length == 0) return true;
        
        boolean allZeros = true;
        boolean allFF = true;
        for (byte b : block) {
            if (b != 0) allZeros = false;
            if (b != (byte)0xFF) allFF = false;
        }
        return allZeros || allFF;
    }
    
    
    private List<String> getSelectedUIDs() {
        List<String> selectedUIDs = new ArrayList<>();
        String selectedText = driversDetectedList.getSelectedText();
        if (selectedText != null && !selectedText.isEmpty()) {
            String[] lines = selectedText.split("\n");
            for (String line : lines) {
                if (line.startsWith("UID: ")) {
                    selectedUIDs.add(line.substring(5).trim());
                }
            }
        }
        if (selectedUIDs.isEmpty()) {
            // If no UIDs are selected, return all detected UIDs
            return rfidCommunicator.getDetectedUIDs();
        }
        return selectedUIDs;
    }
    
   
    private JDialog createStatusDialog(String title) {
        JDialog dialog = new JDialog(this, title, false);
        JTextArea textArea = new JTextArea(20, 50);
        textArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(textArea);
        
        // Create bottom panel for buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        
        // Create Save button
        JButton saveButton = new JButton("Save Results");
        saveButton.addActionListener(e -> saveResults(textArea.getText()));
        
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dialog.dispose());
        
        buttonPanel.add(saveButton);
        buttonPanel.add(closeButton);
        
        // Add components to dialog
        dialog.getContentPane().setLayout(new BorderLayout());
        dialog.getContentPane().add(scrollPane, BorderLayout.CENTER);
        dialog.getContentPane().add(buttonPanel, BorderLayout.SOUTH);
        
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        return dialog;
    }
    

    /**
     * Shows write progress and verification
     */
    private void showWriteVerification(DriverModel model, int current) {
        JDialog dialog = createWriteVerificationDialog("Write Configuration Progress");
        JTextArea textArea = (JTextArea) ((JScrollPane) dialog.getContentPane().getComponent(0)).getViewport().getView();
       
        SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() throws Exception {
                publish("Writing Configuration:");
                publish(String.format("Model: %s v%s", 
                    model.getModelNumber(), model.getVersion()));
                publish(String.format("Current: %dmA", current));
                publish(String.format("PWM Frequency: %dHz", model.getPwmFrequency()));
                publish("");
                
                List<String> uids = rfidCommunicator.getDetectedUIDs();
                if (uids.isEmpty()) {
                    publish("No UIDs detected. Please run inventory first.");
                    return null;
                }
                
                for (String uid : uids) {
                    try {
                        publish(String.format("Processing UID: %s", uid));
                        rfidCommunicator.writeDriverConfiguration(model, current);
                        //rfidCommunicator.writeDriverConfiguration(uid, model, current);
                        
                        // Calculate data for verification
                        int pwmPeriod = 27120000 / model.getPwmFrequency();
                        byte[] pwmData = {
                            (byte)((pwmPeriod >> 8) & 0xFF),
                            (byte)(pwmPeriod & 0xFF),
                            0, 0
                        };
                        
                        int targetDuty = (int)((current / (double)model.getMaxCurrent()) * pwmPeriod);
                        byte[] dutyData = {
                            (byte)((targetDuty >> 8) & 0xFF),
                            (byte)(targetDuty & 0xFF),
                            0, 0
                        };
                        
                        // Verify written data
                        Map<Byte, Boolean> verifyResults = 
                            rfidCommunicator.verifyWrittenData(uid, pwmData, dutyData,
                                model.getModelNumber(), model.getVersion());
                        
                        boolean allVerified = verifyResults.values()
                            .stream()
                            .allMatch(v -> v);
                        
                        if (allVerified) {
                            publish("✓ Write and verify successful");
                        } else {
                            publish("✗ Verification failed:");
                            for (Map.Entry<Byte, Boolean> result : verifyResults.entrySet()) {
                                if (!result.getValue()) {
                                    publish(String.format("  Block 0x%02X: Failed", 
                                        result.getKey()));
                                }
                            }
                        }
                        publish("");
                        
                    } catch (Exception e) {
                        publish(String.format("Error: %s", e.getMessage()));
                        publish("");
                    }
                }
                return null;
            }
            
            @Override
            protected void process(List<String> chunks) {
                for (String chunk : chunks) {
                    textArea.append(chunk + "\n");
                    textArea.setCaretPosition(textArea.getDocument().getLength());
                }
            }
            
            @Override
            protected void done() {
                textArea.append("\nOperation completed.\n");
                addSaveButton(dialog, textArea);
            }
        };
        
        worker.execute();
        dialog.setVisible(true);
    }

    /**
     * Creates write verification dialog
     */
    private JDialog createWriteVerificationDialog(String title) {
        JDialog dialog = new JDialog(this, title, true);
        JTextArea textArea = new JTextArea(25, 60);
        textArea.setEditable(false);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        dialog.setLayout(new BorderLayout(5, 5));
        dialog.add(scrollPane, BorderLayout.CENTER);
        
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        return dialog;
    }

    /**
     * Adds save button to dialog
     */
    private void addSaveButton(JDialog dialog, JTextArea textArea) {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        
        JButton saveButton = new JButton("Save Results");
        saveButton.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            if (fileChooser.showSaveDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                try (PrintWriter writer = new PrintWriter(fileChooser.getSelectedFile())) {
                    writer.write(textArea.getText());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog,
                        "Error saving file: " + ex.getMessage(),
                        "Save Error",
                        JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dialog.dispose());
        
        buttonPanel.add(saveButton);
        buttonPanel.add(closeButton);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.pack();
    }
  
    
    
    private void saveResults(String content) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Read Results");
        fileChooser.setSelectedFile(new File("nlm0011_read_results.csv")); // Changed extension to .csv
        
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                String csvContent = convertToCSVFormat(content);
                
                try (java.io.PrintWriter writer = new java.io.PrintWriter(file)) {
                    writer.print(csvContent);
                }
                
                // Show success message with Excel instructions
                JOptionPane.showMessageDialog(this, 
                    "Results saved successfully to:\n" + file.getAbsolutePath() + 
                    "\n\nTo open in Excel:\n" +
                    "1. Open Excel\n" +
                    "2. Select Data -> From Text/CSV\n" +
                    "3. Select this file and click Import\n" +
                    "4. Ensure 'Comma' is selected as the delimiter\n" +
                    "5. Click Load",
                    "Save Successful", 
                    JOptionPane.INFORMATION_MESSAGE);
                    
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                    "Error saving file: " + ex.getMessage(),
                    "Save Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    

    private String convertToCSVFormat(String content) {
        StringBuilder csv = new StringBuilder();
        
        // Add report title and generation info
        csv.append("NLM0011 Tag Read Report\n");
        csv.append("Generated: " + new java.text.SimpleDateFormat("MM/dd/yyyy HH:mm:ss")
            .format(new java.util.Date()) + "\n\n");
        
        // Add column headers with descriptions
        csv.append("Column Descriptions:\n");
        csv.append("Date,Time - Timestamp when the reading was taken\n");
        csv.append("Tag UID - Unique identifier of the NLM0011 device\n");
        csv.append("Block - Memory block address (0B=PWM Period, 00=Duty Cycle, 0A=Operating Time, 09=On/Off Count, 08=Manufacturing Date)\n");
        csv.append("Raw Data - Hexadecimal data read from the block\n");
        csv.append("PWM Period - Number of clock cycles per PWM period (27.12MHz clock)\n");
        csv.append("PWM Frequency - Calculated frequency in Hz\n");
        csv.append("Duty Cycle Value - Raw duty cycle value in clock cycles\n");
        csv.append("Effective Duty Cycle - Calculated duty cycle percentage\n");
        csv.append("Operating Hours - Total operating time in hours\n");
        csv.append("Power Cycles - Number of power on/off cycles\n");
        csv.append("Last Switch Off - Time since last power off (hh:mm)\n");
        csv.append("Manufacturing Date - Production date (YYYY-MM-DD)\n");
        csv.append("Model Number - LED Driver model number\n");
        csv.append("Version - Firmware version\n\n");

        // Add main data header
        csv.append("=== Measurement Data ===\n");
        csv.append("Date,Time,Tag UID,Block,Raw Data,PWM Period,PWM Frequency,Duty Cycle Value," +
                  "Effective Duty Cycle,Operating Hours,Power Cycles,Last Switch Off,Manufacturing Date," +
                  "Model Number,Version\n");
        
        // Get current timestamp
        String timestamp = new java.text.SimpleDateFormat("MM/dd/yyyy,HH:mm:ss")
            .format(new java.util.Date());
        
        // Split content into individual tag readings
        String[] tagReadings = content.split("Reading data for UID: ");
        
        for (String tagReading : tagReadings) {
            if (!tagReading.trim().isEmpty() && tagReading.contains("Block")) {
                String[] lines = tagReading.split("\n");
                String uid = "";
                String modelNumber = "";
                String version = "";
                String mfgDate = "";
                
                // Extract UID
                for (String line : lines) {
                    if (line.startsWith("UID: ")) {
                        uid = line.substring(5).trim();
                    }
                    // Extract manufacturing date
                    if (line.contains("Manufacturing Date: ") && !line.contains("Error") && 
                        !line.contains("Not programmed")) {
                        mfgDate = line.substring(line.indexOf("Manufacturing Date: ") + 
                            "Manufacturing Date: ".length()).trim();
                    }
                    // Extract model number
                    if (line.contains("Model Number: ")) {
                        modelNumber = line.substring(line.indexOf("Model Number: ") + 
                            "Model Number: ".length()).trim();
                    }
                    // Extract version
                    if (line.contains("Version: ")) {
                        version = line.substring(line.indexOf("Version: ") + 
                            "Version: ".length()).trim();
                    }
                }
                
                // Process Block 0B data
                if (tagReading.contains("Block 0B")) {
                    String rawData = extractValueFromLines(lines, "Raw Data: 0x", "\n");
                    String pwmPeriod = extractValueFromLines(lines, "PWM Period: ", " clock");
                    String pwmFreq = extractValueFromLines(lines, "PWM Frequency: ", " Hz");
                    
                    // Write Block 0B data
                    csv.append(String.format("%s,%s,0B,%s,%s,%s,,,,,,%s,%s,%s\n",
                        timestamp, uid, rawData, pwmPeriod, pwmFreq, 
                        mfgDate, modelNumber, version));
                }
                
                // Process Block 00 data
                if (tagReading.contains("Block 00")) {
                    String rawData = extractValueFromLines(lines, "Raw Data: 0x", "\n");
                    String dutyValue = extractValueFromLines(lines, "Duty Cycle Value: ", " ");
                    String effectiveDuty = extractValueFromLines(lines, "Current Duty Cycle: ", "%");
                    
                    // Write Block 00 data
                    csv.append(String.format("%s,%s,00,%s,,,%s,%s,,,,%s,%s,%s\n",
                        timestamp, uid, rawData, dutyValue, effectiveDuty, 
                        mfgDate, modelNumber, version));
                }
                
                // Process Block 0A data
                if (tagReading.contains("Block 0A")) {
                    String rawData = extractValueFromLines(lines, "Raw Data: 0x", "\n");
                    String opHours = extractValueFromLines(lines, "Total Hours: ", "\n");
                    
                    // Write Block 0A data
                    csv.append(String.format("%s,%s,0A,%s,,,,,%s,,,%s,%s,%s\n",
                        timestamp, uid, rawData, opHours, 
                        mfgDate, modelNumber, version));
                }
                
                // Process Block 09 data
                if (tagReading.contains("Block 09")) {
                    String rawData = extractValueFromLines(lines, "Raw Data: 0x", "\n");
                    String powerCycles = extractValueFromLines(lines, "Power Cycles: ", "\n");
                    String lastSwitchOff = extractValueFromLines(lines, "Last Switch Off: ", "\n");
                    
                    // Write Block 09 data
                    csv.append(String.format("%s,%s,09,%s,,,,,,%s,%s,%s,%s,%s\n",
                        timestamp, uid, rawData, powerCycles, lastSwitchOff, 
                        mfgDate, modelNumber, version));
                }
                
                // Process Block 08 (Manufacturing Date) data
                if (tagReading.contains("Block 08")) {
                    String rawData = extractValueFromLines(lines, "Raw Data: 0x", "\n");
                    
                    // Write Block 08 data
                    csv.append(String.format("%s,%s,08,%s,,,,,,,,,%s,%s,%s\n",
                        timestamp, uid, rawData, 
                        mfgDate, modelNumber, version));
                }
            }
        }
        
        // Add summary section
        csv.append("\nSummary:\n");
        int totalDevices = tagReadings.length - 1; // Subtract 1 for initial empty split
        csv.append("Total Devices Read: " + totalDevices + "\n");
        
        return csv.toString();
    }
    
    

    // Helper method to extract values from multiple lines
 // For extracting values from multiple lines
 // For extracting values from multiple lines
    private String extractValueFromLines(String[] lines, String prefix, String suffix) {
        if (lines == null || prefix == null) {
            System.out.println("Warning: Null input in extractValueFromLines");
            return "";
        }
        
        for (String line : lines) {
            if (line != null && line.contains(prefix)) {
                try {
                    int start = line.indexOf(prefix) + prefix.length();
                    int end = suffix.isEmpty() ? line.length() : line.indexOf(suffix, start);
                    if (end == -1) end = line.length();
                    String value = line.substring(start, end).trim();
                    if (value.isEmpty()) {
                        System.out.println("Warning: Empty value extracted for prefix: " + prefix);
                    }
                    return value;
                } catch (Exception e) {
                    System.out.println("Warning: Error extracting value from lines with prefix '" + 
                        prefix + "' and suffix '" + suffix + "'");
                }
            }
        }
        return "";
    }

    // For extracting values from a single line
    private String extractValue(String line, String prefix, String suffix) {
        try {
            int start = line.indexOf(prefix) + prefix.length();
            int end = line.indexOf(suffix, start);
            return line.substring(start, end).trim();
        } catch (Exception e) {
            return "";
        }
    } 
    
    
   
           
    
    private void writeAllDrivers() {
        try {
            
            totalDrivers=0;
            successCount=0;
            updateDriverDisplayTable();
            
            List<String> detectedUIDs = rfidCommunicator.getDetectedUIDs();
            if (detectedUIDs.isEmpty()) {
                return;
            }

            // Get write data
            int current = Integer.parseInt(driverOutputCurrentField.getText().replaceAll("[^0-9]", ""));
            int selectedIndex = driverModelComboBox.getSelectedIndex();
            DriverModel model = driverModelManager.getDriverModels().get(selectedIndex);

            // Store PWM and duty cycle data
            int pwmPeriod = 27120000 / model.getPwmFrequency();
            byte[] pwmData = new byte[4];
            pwmData[0] = (byte)((pwmPeriod >> 8) & 0xFF);
            pwmData[1] = (byte)(pwmPeriod & 0xFF);
            pwmData[2] = 0;
            pwmData[3] = 0;

            double maxDutyPercent = model.getMaxPwmDutyCycle() / 100.0;
            double currentRatio = current / (double) model.getMaxCurrent();
            int targetDuty = (int)(pwmPeriod * maxDutyPercent * currentRatio);
            byte[] dutyData = new byte[4];
            dutyData[2] = (byte)((targetDuty >> 8) & 0xFF);
            dutyData[3] = (byte)(targetDuty & 0xFF);
            dutyData[0] = 0;
            dutyData[1] = 0;

            // Store mfg date data
            if (!showMfgDateCodeDialog(selectedIndex, current)) {
                return;
            }
            byte[] mfgData = new byte[4];
            String fullDate = mfgDateCode.replaceAll("[^0-9]", "");
            for (int i = 0; i < 8; i += 2) {
                int firstDigit = Character.getNumericValue(fullDate.charAt(i));
                int secondDigit = Character.getNumericValue(fullDate.charAt(i + 1));
                mfgData[i/2] = (byte)((firstDigit << 4) | secondDigit);
            }

            // Do broadcast writes
            rfidCommunicator.writeDriverConfiguration(model, current);
            rfidCommunicator.writeModelAndVersion(model.getModelNumber(), model.getVersion());
            writeMfgDateCode();

            // Verify all UIDs at once using stored data
            //Map<String, String> verificationResults = 
                //rfidCommunicator.verifyBroadcastWrite(detectedUIDs, pwmData, dutyData, mfgData);
            Map<String, String> verificationResults = 
            	    rfidCommunicator.verifyBroadcastWrite(detectedUIDs, pwmData, dutyData, mfgData,
            	        model.getModelNumber(), model.getVersion());
            
            
         // Calculate duty cycle and frequency from the PWM data
            
            double pwmFrequency = 27120000.0 / pwmPeriod;

            int dutyValue = ((dutyData[2] & 0xFF) << 8) | (dutyData[3] & 0xFF);
            double currentDutyCycle = (dutyValue * 100.0) / pwmPeriod;
            
            
            
            
         // Add archiving for each result
            for (String uid : detectedUIDs) {
                String status = verificationResults.get(uid);
                archiveManager.appendOperationData(
                    uid,
                    model.getModelNumber(),
                    model.getVersion(),
                    current,
                    currentDutyCycle,
                    pwmFrequency/1000.0,
                    mfgDateCode,
                    status,
                    "Write All"  // Operation type
                );
            }
            
            // Update display with results
            //int successCount = 0;
            for (String uid : detectedUIDs) {
                String status = verificationResults.get(uid);
                totalDrivers++;
                //addTableEntry(uid, model, current, status);
                if ("Success".equals(status)) {
                    successCount++;
                }
                addTableEntry(uid, model, current, status);
            }

            if (successCount > 0) {
            	
                JOptionPane.showMessageDialog(this,
                    String.format("Successfully Configured %d Drivers", successCount),
                    "Write Complete", JOptionPane.INFORMATION_MESSAGE);
            }

        } catch (Exception ex) {
            NLM0011Logger.error("Write All Drivers error", ex);
        }
    }
    

    
    
       
           
    private void updateResultField(String message) {
        resultField.setText(message);
    }

    private void printWriteSummary() {
        // Implement logic to print write summary
        JOptionPane.showMessageDialog(this, "Printing write summary...");
    }

    private void changeLoadFolder() {
        // Implement logic to change load folder
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFolder = fileChooser.getSelectedFile();
            JOptionPane.showMessageDialog(this, "Load folder changed to: " + selectedFolder.getAbsolutePath());
        }
    }

    private void eraseSelectedDrivers() {
        // Implement logic to erase selected drivers
        JOptionPane.showMessageDialog(this, "Erasing selected drivers...");
    }

    private void eraseAllDrivers() {
        // Implement logic to erase all drivers
        JOptionPane.showMessageDialog(this, "Erasing all drivers...");
    }
    
    private String truncateString(String str, int maxLength) {
    if (str == null || str.length() <= maxLength) {
        return str;
    }
    return str.substring(0, maxLength);
}

private String getReaderInfo() {
    // Implement the logic to get the actual RFID reader info
    // For now, we'll return a placeholder string
    return "RFID Reader Info";
}

private String bytesToHex(byte[] bytes) {
    if (bytes == null) return "null";
    StringBuilder sb = new StringBuilder();
    for (byte b : bytes) {
        sb.append(String.format("%02X", b));
    }
    return sb.toString();
}


private void startAutoMode() {
    if (autoModeTimer != null && autoModeTimer.isRunning()) {
        return;
    }
    
    isAutoModeRunning = true;
    processedUIDs.clear();
    totalDrivers = 0;
    //initializeAutoModeTable();
    updateDriverDisplayTable();
    
    // Initialize and show status dialog without success popup
    initializeAutoModeDialog();
    autoModeDialog.setVisible(true);
    
    // Start timers
    blinkTimer.start();
    countdownTimer.start();
    
    autoModeTimer = new Timer(2000, e -> {
        performAutoModeOperation();
    });
    autoModeTimer.start();
    
    startAutomodeBtn.setEnabled(false);
    stopAutomodeBtn.setEnabled(true);
    automodeStatusLabel.setText("Automode Status: Active");
    automodeStatusLabel.setForeground(Color.GREEN);
}



private void showCompletionSummary() {
    if (totalDrivers > 0) {
        String message = String.format(
            "Auto Mode Complete\n\n" +
            "Total Tags Processed: %d\n" +
            "Start Time: %s\n" +
            "End Time: %s\n" +
            "Date Code: %s",
            totalDrivers,
            dateFormat.format(new Date()),
            dateFormat.format(new Date()),
            mfgDateCodeForAutoMode != null ? mfgDateCodeForAutoMode : "Not Set"
        );
        
        // Just log it instead of showing popup
        NLM0011Logger.info(message);
       // updateTotalDriversCount();
    }
}



private void stopAutoMode() {
    if (autoModeTimer != null) {
        autoModeTimer.stop();
        autoModeTimer = null;
    }
    if (countdownTimer != null) {
        countdownTimer.stop();
        countdownTimer = null;
    }
    if (blinkTimer != null) {
        blinkTimer.stop();
        blinkTimer = null;
    }
    
    isAutoModeRunning = false;

    // Check if any drivers were configured before stopping
    if (totalDrivers > 0) {
        JOptionPane.showMessageDialog(this,
            String.format("Successfully Configured %d Drivers", successCount),
            "Auto Mode Complete",
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    // Re-enable Start Auto Mode if Programming Screen is still enabled
    if (enableProgrammingScreenBtn.isSelected()) {
        startAutomodeBtn.setEnabled(true);
    }
    stopAutomodeBtn.setEnabled(false);
    automodeStatusLabel.setText("Automode Status: Not Active");
    automodeStatusLabel.setForeground(Color.BLACK);
    
    if (autoModeDialog != null) {
        autoModeDialog.dispose();
        autoModeDialog = null;
    }
    
    // Reset counters
    processedUIDs.clear();
    totalDrivers = 0;
    countdownSeconds = 30;
}


private void showCompletionPopup() {
    if (processedUIDs.isEmpty()) {
        JOptionPane.showMessageDialog(this,
            "No Drivers Configured",
            "Auto Mode Complete",
            JOptionPane.INFORMATION_MESSAGE);
    } else {
        JOptionPane.showMessageDialog(this,
            String.format("Successfully Configured %d Drivers", successCount),
            "Auto Mode Complete",
            JOptionPane.INFORMATION_MESSAGE);
    }
}



private void initializeAutoModeDialog() {
    // Create dialog
    autoModeDialog = new JDialog(this, "Auto Mode Status", false);  // false = non-modal
    autoModeDialog.setLayout(new BorderLayout(10, 10));
    autoModeDialog.setSize(300, 200);
    autoModeDialog.setLocationRelativeTo(this);
    
    // Create main panel with padding
    JPanel mainPanel = new JPanel(new GridLayout(4, 1, 5, 5));
    mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    
    // Status label with blinking effect
    statusLabel = new JLabel("AUTO MODE ACTIVE", JLabel.CENTER);
    statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
    statusLabel.setForeground(Color.RED);
    
    // Timer label
    timerLabel = new JLabel("Time Remaining: 30s", JLabel.CENTER);
    timerLabel.setFont(DATA_FONT);
    
    // Count label
    countLabel = new JLabel("Drivers Processed: 0", JLabel.CENTER);
    countLabel.setFont(DATA_FONT);
    
    // Button panel
    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
    JButton continueBtn = new JButton("Continue");
    JButton stopBtn = new JButton("Stop");
    
    // Add action listeners
    continueBtn.addActionListener(e -> resetTimer());
    stopBtn.addActionListener(e -> {
        stopAutoMode();
        autoModeDialog.dispose();
    });
    
    buttonPanel.add(continueBtn);
    buttonPanel.add(stopBtn);
    
    // Add components to main panel
    mainPanel.add(statusLabel);
    mainPanel.add(timerLabel);
    mainPanel.add(countLabel);
    mainPanel.add(buttonPanel);
    
    autoModeDialog.add(mainPanel);
    
    // Setup blink timer
    blinkTimer = new Timer(500, e -> {
        if (statusLabel.getForeground() == Color.RED) {
            statusLabel.setForeground(Color.BLACK);
        } else {
            statusLabel.setForeground(Color.RED);
        }
    });
    
    // Setup countdown timer
    countdownTimer = new Timer(1000, e -> {
        countdownSeconds--;
        timerLabel.setText("Time Remaining: " + countdownSeconds + "s");
        if (countdownSeconds <= 0) {
            ((Timer)e.getSource()).stop();
            handleTimeout();
        }
    });
}


private void resetTimer() {
    countdownSeconds = 30;
    timerLabel.setText("Time Remaining: 30s");
    if (!countdownTimer.isRunning()) {
        countdownTimer.start();
    }
}




private void handleTimeout() {
    countdownTimer.stop();
    
    if (processedUIDs.isEmpty()) {
        JOptionPane.showMessageDialog(this, 
            "Auto Mode Stopped - No Drivers Detected/Configured",
            "Auto Mode Complete",
            JOptionPane.INFORMATION_MESSAGE);
    } else {
        JOptionPane.showMessageDialog(this,
            String.format("Successfully Configured %d Drivers", successCount),
            "Auto Mode Complete",
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    stopAutoMode();
    if (autoModeDialog != null) {
        autoModeDialog.dispose();
    }
}




private void performAutoModeOperation() {
    try {
        String inventory = rfidCommunicator.performInventory();
        List<String> uids = rfidCommunicator.getDetectedUIDs();

        if (!uids.isEmpty()) {
            boolean newTagFound = false;

            // Check for unprocessed UIDs
            List<String> unprocessedUIDs = new ArrayList<>();
            for (String uid : uids) {
                if (!processedUIDs.contains(uid)) {
                    unprocessedUIDs.add(uid);
                    newTagFound = true;
                }
            }

            if (newTagFound) {
                // Reset counts and setup display at start of new session
                if (processedUIDs.isEmpty()) {
                    totalDrivers = 0;
                    successCount = 0;
                    updateDriverDisplayTable();
                }

                // Store write data
                int current = Integer.parseInt(driverOutputCurrentField.getText().replaceAll("[^0-9]", ""));
                int selectedIndex = driverModelComboBox.getSelectedIndex();
                DriverModel model = driverModelManager.getDriverModels().get(selectedIndex);

                // Prepare PWM and duty cycle data
                int pwmPeriod = 27120000 / model.getPwmFrequency();
                byte[] pwmData = new byte[4];
                pwmData[0] = (byte)((pwmPeriod >> 8) & 0xFF);
                pwmData[1] = (byte)(pwmPeriod & 0xFF);
                pwmData[2] = 0;
                pwmData[3] = 0;

                double maxDutyPercent = model.getMaxPwmDutyCycle() / 100.0;
                double currentRatio = current / (double) model.getMaxCurrent();
                int targetDuty = (int)(pwmPeriod * maxDutyPercent * currentRatio);
                byte[] dutyData = new byte[4];
                dutyData[2] = (byte)((targetDuty >> 8) & 0xFF);
                dutyData[3] = (byte)(targetDuty & 0xFF);
                dutyData[0] = 0;
                dutyData[1] = 0;

                // Store mfg date data
                byte[] mfgData = new byte[4];
                String fullDate = mfgDateCodeForAutoMode.replaceAll("[^0-9]", "");
                for (int i = 0; i < 8; i += 2) {
                    int firstDigit = Character.getNumericValue(fullDate.charAt(i));
                    int secondDigit = Character.getNumericValue(fullDate.charAt(i + 1));
                    mfgData[i/2] = (byte)((firstDigit << 4) | secondDigit);
                }

                try {
                    // Do broadcast writes
                    rfidCommunicator.writeDriverConfiguration(model, current);
                    rfidCommunicator.writeModelAndVersion(model.getModelNumber(), model.getVersion());
                    writeMfgDateCode();

                    // Verify all new UIDs using stored data
                    //Map<String, String> verificationResults = 
                        //rfidCommunicator.verifyBroadcastWrite(unprocessedUIDs, pwmData, dutyData, mfgData);
                    Map<String, String> verificationResults = 
                    	    rfidCommunicator.verifyBroadcastWrite(unprocessedUIDs, pwmData, dutyData, mfgData,
                    	        model.getModelNumber(), model.getVersion());
                   
                 // Calculate duty cycle and frequency from the PWM data
                    
                    double pwmFrequency = 27120000.0 / pwmPeriod;

                    int dutyValue = ((dutyData[2] & 0xFF) << 8) | (dutyData[3] & 0xFF);
                    double currentDutyCycle = (dutyValue * 100.0) / pwmPeriod;
                    
                    
                    
                 // Add archiving for each result
                    for (String uid : unprocessedUIDs) {
                        String status = verificationResults.get(uid);
                        archiveManager.appendOperationData(
                            uid,
                            model.getModelNumber(),
                            model.getVersion(),
                            current,
                            currentDutyCycle,
                            pwmFrequency/1000.0,
                            mfgDateCodeForAutoMode,
                            status,
                            "Auto Mode"  // Operation type
                        );
                    }
                    
                    
                    
                    // Update display and counts
                    for (String uid : unprocessedUIDs) {
                        String status = verificationResults.get(uid);
                        processedUIDs.add(uid);
                        totalDrivers++;  // Count every processed tag
                        if ("Success".equals(status)) {
                            successCount++;  // Count successful writes
                            countLabel.setText("Drivers Processed: " + successCount);  // Show successful writes in status
                        }
                        addTableEntry(uid, model, current, status);
                    }

                } catch (Exception e) {
                    NLM0011Logger.error("Auto mode operation error", e);
                    for (String uid : unprocessedUIDs) {
                        addTableEntry(uid, model, current, "Error");
                    }
                }

                resetTimer();
            }
        }
    } catch (Exception ex) {
        NLM0011Logger.error("Auto mode operation error", ex);
    }
}





private void updateTotalDriversCount() {
    String content = driversDetectedList.getText();
    int caretPosition = driversDetectedList.getCaretPosition();
    
    // Split into lines while preserving formatting
    String[] lines = content.split("\n", -1);  // -1 preserves trailing empty strings
    
    if (lines.length >= 2) {
        // Update just the total line
        lines[1] = String.format("%-45s %35s",
            "Date: " + dateFormat.format(new Date()),
            "Total Drivers: " + totalDrivers);
            
        // Rejoin with original line separators
        driversDetectedList.setText(String.join("\n", lines));
        
        // Restore caret position to prevent scroll jumping
        driversDetectedList.setCaretPosition(caretPosition);
    }
}




private void updateDriverDisplayTable() {
    StringBuilder table = new StringBuilder();
    String header = String.format(
        "%-16s %-15s %-7s %-10s %-8s %-6s %-8s %8s\n",
        "UID", "Model", "Ver", "Current(mA)", "Duty%", "Freq(khz)", "MfgDate", "Status"
    );

    String separator = new String(new char[90]).replace('\0', '-') + "\n";

    table.append("\n");
    table.append("                         Driver Configuration Data\n");
    table.append("Time:                    Date: " + dateFormat.format(new Date()) + "\n");  // Simple date only
    table.append(separator);
    table.append(header);
    table.append(separator);

    driversDetectedList.setFont(monospaceFont);
    driversDetectedList.setText(table.toString());
}




private void addTableEntry(String uid, DriverModel model, int current, String status) {
    // Get current content
    String content = driversDetectedList.getText();
    String[] lines = content.split("\n", -1);

    // Update header line with current counts (now line[2] to preserve "Driver Configuration Data")
    if (lines.length >= 3) {  // Changed from 2 to 3
        lines[2] = String.format(" Time: %s          Date: %-14s Total Drivers: %d    Successful Writes: %d", 
        	new SimpleDateFormat("HH:mm:ss").format(new Date()),
        	dateFormat.format(new Date()), 
            totalDrivers,
            successCount);
    }

    // Format new entry
    String displayStatus = status;
    if (status.equals("Failed") || status.equals("Error")) {
    	displayStatus = "   "+ status + "***"; 
    }
    
    String entry = String.format("%-16s %-15s %-7s %5d %11.1f%% %6.1f %13s %9s\n",
        uid,
        model.getModelNumber(),
        model.getVersion(),
        current,
        (current / (double)model.getMaxCurrent()) * model.getMaxPwmDutyCycle(),
        model.getPwmFrequency() / 1000.0,
        mfgDateCodeForAutoMode,
        displayStatus);

    // Combine header and append new entry
    driversDetectedList.setText(String.join("\n", lines));
    driversDetectedList.append(entry);
}




private void updateDriverDisplayTableRead() {
    StringBuilder table = new StringBuilder();
    String header = String.format(
        "%-16s %-15s %-7s %-10s %-8s %-8s %-10s\n",
        "UID", "Model", "Ver", "Current(mA)", "Duty %", "Freq(khz)", "MfgDate"
    );

    String separator = new String(new char[81]).replace('\0', '-') + "\n";

    table.append("\n");
    table.append("                   Driver Configuration Data\n");
    table.append("Time:                   Date: " + dateFormat.format(new Date()) + "\n");
    table.append(separator);
    table.append(header);
    table.append(separator);

    driversDetectedList.setFont(monospaceFont);
    driversDetectedList.setText(table.toString());
}

private void addTableEntryRead(String uid, String model, String version, int current,
        double dutyCycle, double freq, String mfgDate) {
// Get current content
String content = driversDetectedList.getText();
String[] lines = content.split("\n", -1);

// Update header line with current count (line[2] to preserve "Driver Configuration Data")
if (lines.length >= 3) {
lines[2] = String.format(" Time: %s       Date: %-25s Total Drivers: %d",
		new SimpleDateFormat("HH:mm:ss").format(new Date()),
		dateFormat.format(new Date()),
		totalDrivers);
}

// Format new entry
String entry = String.format("%-16s %-15s %-7s %6d %10.1f%% %7.1f %12s\n",
uid,
model,
version,
current,
dutyCycle,
freq,
mfgDate);

// Combine header and append new entry
driversDetectedList.setText(String.join("\n", lines));
driversDetectedList.append(entry);
}


private void handleAutoModeError(Exception ex) {
    stopAutoMode();
    JOptionPane.showMessageDialog(this,
        "Auto mode error: " + ex.getMessage(),
        "Auto Mode Error",
        JOptionPane.ERROR_MESSAGE);
}



private void saveConfigurationData() {
    JFileChooser fileChooser = new JFileChooser();
    fileChooser.setDialogTitle("Save Configuration Data");
    
    // Add file filters
    fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
        "Text Files (*.txt)", "txt"));
    fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
        "CSV Files (*.csv)", "csv"));
    
    // Set default filename with timestamp
    String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
    fileChooser.setSelectedFile(new File("driver_config_" + timestamp + ".txt"));
    
    if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
        File file = fileChooser.getSelectedFile();
        
        // Add extension if not present
        String extension = fileChooser.getFileFilter().getDescription().contains("CSV") ? ".csv" : ".txt";
        if (!file.getName().toLowerCase().endsWith(extension)) {
            file = new File(file.getAbsolutePath() + extension);
        }
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
            if (extension.equals(".csv")) {
                writer.write(convertToCSV(driversDetectedList.getText()));
            } else {
                writer.write(driversDetectedList.getText());
            }
            JOptionPane.showMessageDialog(this,
                "Configuration data saved successfully to:\n" + file.getAbsolutePath(),
                "Save Successful",
                JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Error saving file: " + ex.getMessage(),
                "Save Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }
}


}


    // Variables declaration - do not modify                     
    // End of variables declaration                     