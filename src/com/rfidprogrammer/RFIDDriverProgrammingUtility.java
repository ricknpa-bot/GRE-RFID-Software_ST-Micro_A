package com.rfidprogrammer;
/*This is the GRE Alpha Manufacturing version of the RFID PC software — ST25DV02K-W1*/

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
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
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

@SuppressWarnings("unused")
public class RFIDDriverProgrammingUtility extends javax.swing.JFrame {
    private static final long serialVersionUID = 1L;

    private RFIDCommunicator rfidCommunicator;
    private RFIDArchiveManager archiveManager;
    private DriverModelManager driverModelManager;

    private Timer autoModeTimer;
    private boolean isAutoModeRunning = false;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("MM/dd/yyyy");
    private Font monospaceFont = new Font(Font.MONOSPACED, Font.PLAIN, 18);

    private JPanel headerPanel, mainPanel, leftPanel, rightPanel, tabPanel;
    private JLabel logoLabel, titleLabel, rfidReaderInfoLabel;
    private JButton driverSettingsBtn;
    private JComboBox<String> driverModelComboBox;
    private JTextField driverOutputCurrentField, voutMinField, voutMaxField;
    // ST25DV factory-specific input fields
    private JTextField versionField;
    private JTextField factoryIdField;
    private JTextField dateYearField, dateMonthField, dateDayField;

    private JToggleButton enableProgrammingScreenBtn;
    private JButton searchDriversBtn, readSelectedDriversBtn;
    private JButton writeAllDriversBtn, startAutomodeBtn, stopAutomodeBtn, printWriteSummaryBtn;
    private JButton changeFolderBtn;
    private JTextArea driversDetectedList;
    private JLabel automodeStatusLabel;
    private JCheckBox connectRFIDReaderCheck;
    private JButton exitBtn;

    private JTextField resultField;
    private JCheckBox dataModulationCheck;

    private JDialog autoModeDialog;
    private JLabel statusLabel;
    private JLabel timerLabel;
    private JLabel countLabel;
    private Timer blinkTimer;
    private Timer countdownTimer;
    private int countdownSeconds = 30;
    private int totalDrivers = 0;
    private int successCount = 0;
    private Set<String> processedUIDs = new HashSet<>();
    private boolean isAutoModeActive = false;
    private String mfgDateCodeForAutoMode;

    private static final Font HEADER_FONT = new Font(Font.MONOSPACED, Font.BOLD, 14);
    private static final Font DATA_FONT   = new Font(Font.MONOSPACED, Font.PLAIN, 14);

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
            JOptionPane.showMessageDialog(this,
                "Failed to load driver models: " + e.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
            driverModelComboBox.setEnabled(false);
            driverOutputCurrentField.setEnabled(false);
            voutMinField.setEnabled(false);
            voutMaxField.setEnabled(false);
            writeAllDriversBtn.setEnabled(false);
        }

        setupButtonLogic();
        enableProgrammingScreenBtn.setEnabled(false);
        setRightPanelEnabled(false);
        updateEnableProgrammingScreenButton();
    }

    private void initializeManagers() {
        driverModelManager = new DriverModelManager(null);
        rfidCommunicator = new RFIDCommunicator(driverModelManager);
        driverModelManager.setRFIDCommunicator(rfidCommunicator);
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGap(0, 400, Short.MAX_VALUE));
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGap(0, 300, Short.MAX_VALUE));
        pack();
    }

    private void createComponents() {
        headerPanel  = new JPanel();
        mainPanel    = new JPanel();
        leftPanel    = new JPanel();
        rightPanel   = new JPanel();
        tabPanel     = new JPanel();
        logoLabel    = new JLabel();
        titleLabel   = new JLabel("RFID DRIVER PROGRAMMING UTILITY");
        rfidReaderInfoLabel = new JLabel("");
        driverSettingsBtn   = new JButton("Driver Settings");
        driverModelComboBox = new JComboBox<>();
        driverOutputCurrentField = new JTextField();
        voutMinField  = new JTextField();
        voutMaxField  = new JTextField();
        versionField  = new JTextField(6);
        factoryIdField = new JTextField(3);
        dateYearField  = new JTextField(5);
        dateMonthField = new JTextField(3);
        dateDayField   = new JTextField(3);
        enableProgrammingScreenBtn = new JToggleButton("Enable Programming Screen");
        searchDriversBtn      = new JButton("Search Drivers");
        readSelectedDriversBtn = new JButton("Read Detected Drivers");
        writeAllDriversBtn    = new JButton("Write All Drivers");
        startAutomodeBtn      = new JButton("Start Automode");
        stopAutomodeBtn       = new JButton("Stop Automode");
        printWriteSummaryBtn  = new JButton("Print Read/Write Summary");
        changeFolderBtn       = new JButton("Change Archive Folder");
        driversDetectedList   = new JTextArea();
        driversDetectedList.setEditable(false);
        driversDetectedList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 18));
        automodeStatusLabel   = new JLabel("Automode Status: Not Active");
        connectRFIDReaderCheck = new JCheckBox("Connect RFID Reader");
        exitBtn    = new JButton("Exit");
        resultField = new JTextField();
        dataModulationCheck = new JCheckBox("10% Data Modulation");
    }

    private void setupCustomComponents() {
        setTitle("RFID Driver Programming Utility");
        setSize(1280, 850);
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
        JPanel logoPanel = new JPanel(new BorderLayout());
        logoPanel.setOpaque(false);
        loadLogo();
        logoPanel.add(logoLabel, BorderLayout.CENTER);
        logoPanel.setPreferredSize(new Dimension(260, 70));

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(new Color(0, 129, 204));
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        titlePanel.add(titleLabel, BorderLayout.CENTER);

        exitBtn.setBackground(Color.ORANGE);
        exitBtn.addActionListener(this::exitButtonClicked);

        headerPanel.add(logoPanel, BorderLayout.WEST);
        headerPanel.add(titlePanel, BorderLayout.CENTER);
        headerPanel.add(exitBtn, BorderLayout.EAST);
    }

    private void createTabPanel() {
        tabPanel.setLayout(new BoxLayout(tabPanel, BoxLayout.Y_AXIS));
        tabPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 10));
        driverSettingsBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        tabPanel.add(driverSettingsBtn);
        tabPanel.add(Box.createVerticalStrut(10));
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
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.gridx = 0;
        gbc.gridy = 0;

        FontMetrics fm = driverModelComboBox.getFontMetrics(driverModelComboBox.getFont());
        int cbWidth = fm.charWidth('m') * 16;
        int cbHeight = fm.getHeight();
        Dimension fieldSize = new Dimension(cbWidth, cbHeight + 5);
        driverModelComboBox.setPreferredSize(fieldSize);
        driverOutputCurrentField.setPreferredSize(fieldSize);
        voutMinField.setPreferredSize(fieldSize);
        voutMaxField.setPreferredSize(fieldSize);

        // Driver Model
        upperPanel.add(new JLabel("Driver Model:"), gbc); gbc.gridy++;
        upperPanel.add(driverModelComboBox, gbc); gbc.gridy++;

        // Target Current
        upperPanel.add(new JLabel("Target Output Current (mA):"), gbc); gbc.gridy++;
        upperPanel.add(driverOutputCurrentField, gbc); gbc.gridy++;

        // Min / Max current range
        upperPanel.add(new JLabel("Min Current (mA):"), gbc); gbc.gridy++;
        upperPanel.add(voutMinField, gbc); gbc.gridy++;

        upperPanel.add(new JLabel("Max Current (mA):"), gbc); gbc.gridy++;
        upperPanel.add(voutMaxField, gbc); gbc.gridy++;

        // Version
        upperPanel.add(new JLabel("Version (e.g. 01.00, max 5 chars):"), gbc); gbc.gridy++;
        versionField.setPreferredSize(new Dimension(cbWidth, cbHeight + 5));
        upperPanel.add(versionField, gbc); gbc.gridy++;

        // Factory ID
        upperPanel.add(new JLabel("Factory ID (2 ASCII chars):"), gbc); gbc.gridy++;
        factoryIdField.setPreferredSize(new Dimension(60, cbHeight + 5));
        upperPanel.add(factoryIdField, gbc); gbc.gridy++;

        // Manufacturing Date — three separate fields joined by "/"
        upperPanel.add(new JLabel("Mfg Date (YYYY / MM / DD):"), gbc); gbc.gridy++;
        JPanel datePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        datePanel.setOpaque(false);
        dateYearField.setPreferredSize(new Dimension(55, cbHeight + 5));
        dateMonthField.setPreferredSize(new Dimension(35, cbHeight + 5));
        dateDayField.setPreferredSize(new Dimension(35, cbHeight + 5));
        datePanel.add(dateYearField);
        datePanel.add(new JLabel("/"));
        datePanel.add(dateMonthField);
        datePanel.add(new JLabel("/"));
        datePanel.add(dateDayField);
        upperPanel.add(datePanel, gbc); gbc.gridy++;

        leftPanel.add(upperPanel);
        leftPanel.add(Box.createVerticalGlue());

        JPanel rfidPanel = new JPanel(new GridBagLayout());
        gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.gridx = 0; gbc.gridy = 0;
        dataModulationCheck.setSelected(true);
        dataModulationCheck.setToolTipText("Select for 10% modulation, unselect for 100% modulation");
        rfidPanel.add(dataModulationCheck, gbc); gbc.gridy++;
        rfidPanel.add(connectRFIDReaderCheck, gbc); gbc.gridy++;
        rfidReaderInfoLabel.setPreferredSize(new Dimension(160, 20));
        rfidPanel.add(rfidReaderInfoLabel, gbc);
        leftPanel.add(rfidPanel);
    }

    private void createRightPanel() {
        rightPanel.setLayout(new BorderLayout());

        JPanel topRightPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topRightPanel.add(enableProgrammingScreenBtn);
        rightPanel.add(topRightPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout());
        driversDetectedList.setBorder(BorderFactory.createTitledBorder("Drivers Detected List"));
        JScrollPane scrollPane = new JScrollPane(driversDetectedList);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        centerPanel.add(scrollPane, BorderLayout.CENTER);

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
        rightPanel.add(new JPanel(), BorderLayout.SOUTH);
    }

    // -------------------------------------------------------------------------
    // Input validation helpers
    // -------------------------------------------------------------------------

    /**
     * Validates the three date fields and returns "YYYY/MM/DD", or shows an error
     * dialog and returns null. Always called on the EDT before any write operation.
     */
    private String buildMfgDate() {
        String year  = dateYearField.getText().trim();
        String month = dateMonthField.getText().trim();
        String day   = dateDayField.getText().trim();

        if (!year.matches("[0-9]{4}")) {
            JOptionPane.showMessageDialog(this, "Year must be 4 digits (e.g. 2026).",
                "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int monthInt, dayInt;
        try {
            monthInt = Integer.parseInt(month);
            dayInt   = Integer.parseInt(day);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Month and day must be numeric.",
                "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        if (monthInt < 1 || monthInt > 12) {
            JOptionPane.showMessageDialog(this, "Month must be 01-12.",
                "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        if (dayInt < 1 || dayInt > 31) {
            JOptionPane.showMessageDialog(this, "Day must be 01-31.",
                "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return String.format("%s/%02d/%02d", year, monthInt, dayInt);
    }

    // -------------------------------------------------------------------------
    // Button logic
    // -------------------------------------------------------------------------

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
                            "Connection Error", JOptionPane.ERROR_MESSAGE);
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
                            "Configuration Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        });

        startAutomodeBtn.addActionListener(e -> {
            if (!isAutoModeRunning) {
                try {
                    String currentStr = driverOutputCurrentField.getText().replaceAll("[^0-9]", "");
                    if (currentStr.isEmpty())
                        throw new IllegalArgumentException("Please enter a valid target current");
                    String minStr = voutMinField.getText().replaceAll("[^0-9]", "");
                    String maxStr = voutMaxField.getText().replaceAll("[^0-9]", "");
                    if (minStr.isEmpty() || maxStr.isEmpty())
                        throw new IllegalArgumentException("Please enter Min and Max Current values");
                    String version = versionField.getText().trim();
                    if (version.isEmpty() || version.length() > 5)
                        throw new IllegalArgumentException("Version must be 1-5 characters (e.g. 01.00)");
                    String factoryId = factoryIdField.getText().trim();
                    if (factoryId.length() != 2)
                        throw new IllegalArgumentException("Factory ID must be exactly 2 characters");
                    String mfgDate = buildMfgDate();
                    if (mfgDate == null) return;
                    mfgDateCodeForAutoMode = mfgDate;
                    startAutoMode();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this,
                        "Error starting auto mode: " + ex.getMessage(),
                        "Auto Mode Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        stopAutomodeBtn.addActionListener(e -> stopAutoMode());

        readSelectedDriversBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JDialog optionDialog = new JDialog(RFIDDriverProgrammingUtility.this, "Select Read Mode", true);
                optionDialog.setLayout(new BorderLayout(10, 10));
                JPanel bp = new JPanel(new GridLayout(2, 1, 5, 5));
                bp.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
                JButton summaryBtn  = new JButton("Summary Read");
                JButton detailedBtn = new JButton("Detailed Read");
                summaryBtn.setToolTipText("Tabular view of all NDEF fields and current");
                detailedBtn.setToolTipText("Full device info and raw PWM register view");
                summaryBtn.addActionListener(ev -> { optionDialog.dispose(); readSelectedDriversSummary(); });
                detailedBtn.addActionListener(ev -> { optionDialog.dispose(); readSelectedDriversDetailed(); });
                bp.add(summaryBtn);
                bp.add(detailedBtn);
                JLabel desc = new JLabel("<html><center>Summary: table of model/version/date/current<br>"
                    + "Detailed: full NDEF + raw PWM register</center></html>");
                desc.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
                desc.setHorizontalAlignment(JLabel.CENTER);
                optionDialog.add(desc, BorderLayout.NORTH);
                optionDialog.add(bp, BorderLayout.CENTER);
                optionDialog.pack();
                optionDialog.setLocationRelativeTo(RFIDDriverProgrammingUtility.this);
                optionDialog.setVisible(true);
            }
        });

        writeAllDriversBtn.addActionListener(e -> writeAllDrivers());

        driverOutputCurrentField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                try {
                    String currentStr = driverOutputCurrentField.getText().replaceAll("[^0-9]", "");
                    int selectedIndex = driverModelComboBox.getSelectedIndex();
                    driverModelManager.validateCurrentInput(currentStr, selectedIndex);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this,
                        ex.getMessage(), "Invalid Input", JOptionPane.ERROR_MESSAGE);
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
                        "Please connect the RFID reader first.", "Reader Not Connected",
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }
                searchDriversBtn.setEnabled(false);
                driversDetectedList.setText("Searching for drivers...");

                SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
                    @Override
                    protected String doInBackground() throws Exception {
                        if (!rfidCommunicator.isReaderConnected())
                            throw new Exception("RFID reader is not connected.");
                        rfidCommunicator.performRFReset();
                        return rfidCommunicator.performInventory();
                    }
                    @Override
                    protected void done() {
                        try {
                            String result = get();
                            driversDetectedList.setText(result);
                            int count = 0;
                            for (String line : result.split("\n")) {
                                if (line.startsWith("UID:")) count++;
                            }
                            if (result.startsWith("No Drivers") || result.startsWith("Invalid Drivers")) {
                                JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this,
                                    result, "Inventory Message", JOptionPane.WARNING_MESSAGE);
                            } else {
                                JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this,
                                    String.format("Inventory completed — %d Driver(s) Detected", count),
                                    "Inventory Success", JOptionPane.INFORMATION_MESSAGE);
                            }
                        } catch (Exception ex) {
                            driversDetectedList.setText("Error performing inventory");
                            JOptionPane.showMessageDialog(RFIDDriverProgrammingUtility.this,
                                "Error: " + ex.getMessage(), "Inventory Error", JOptionPane.ERROR_MESSAGE);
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
                JOptionPane.showMessageDialog(this, "No data to save/print.", "No Data",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }
            setupPrintSaveDialog();
        });

        changeFolderBtn.addActionListener(e -> archiveManager.changeArchiveLocation());
    }

    // -------------------------------------------------------------------------
    // Read operations
    // -------------------------------------------------------------------------

    private void readSelectedDriversSummary() {
        try {
            totalDrivers = 0;
            updateDriverDisplayTableRead();

            List<String> selectedUIDs = rfidCommunicator.getDetectedUIDs();
            if (selectedUIDs.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "No UIDs detected. Please run Search first.", "Read Error",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            for (String uid : selectedUIDs) {
                try {
                    St25dvDeviceInfo info = rfidCommunicator.readDeviceInfo(uid);
                    St25dvPwmChannel pwm  = rfidCommunicator.readPwmChannel(
                        uid, RFIDCommunicator.ST25DV_PWM1_CTRL_BLOCK);
                    Integer currentMa = pwm.calculateCurrentMa(info.getMinCurrentMa(), info.getMaxCurrentMa());
                    totalDrivers++;
                    addTableEntryRead(uid,
                        info.getModelNumber(), info.getVersionNumber(),
                        info.getFactoryId(), info.getMfgDate(),
                        currentMa != null ? currentMa : 0);
                } catch (Exception e) {
                    NLM0011Logger.error("Error reading UID " + uid, e);
                    addTableEntryRead(uid, "Error", "", "", "", 0);
                }
            }
        } catch (Exception ex) {
            NLM0011Logger.error("Read summary error", ex);
            JOptionPane.showMessageDialog(this, "Read error: " + ex.getMessage(),
                "Read Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void readSelectedDriversDetailed() {
        JDialog statusDialog = createStatusDialog("Driver Detail Read");
        JTextArea statusArea = (JTextArea)
            ((JScrollPane) statusDialog.getContentPane().getComponent(0)).getViewport().getView();

        SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
            @Override
            protected Void doInBackground() throws Exception {
                publish("Starting detailed read...");
                if (!rfidCommunicator.isReaderConnected())
                    throw new Exception("RFID reader is not connected.");

                List<String> uids = rfidCommunicator.getDetectedUIDs();
                if (uids.isEmpty())
                    throw new Exception("No UIDs detected. Run Search first.");

                for (String uid : uids) {
                    publish("--- UID: " + uid + " ---");
                    try {
                        St25dvDeviceInfo info = rfidCommunicator.readDeviceInfo(uid);
                        publish(String.format("  Model:     %s", info.getModelNumber()));
                        publish(String.format("  Version:   %s", info.getVersionNumber()));
                        publish(String.format("  MfgDate:   %s", info.getMfgDate()));
                        publish(String.format("  FactoryID: %s", info.getFactoryId()));
                        publish(String.format("  MinCurrent:%s mA", info.getMinCurrentMa()));
                        publish(String.format("  MaxCurrent:%s mA", info.getMaxCurrentMa()));

                        St25dvPwmChannel pwm = rfidCommunicator.readPwmChannel(
                            uid, RFIDCommunicator.ST25DV_PWM1_CTRL_BLOCK);
                        publish(String.format("  PWM Enabled:   %s", pwm.isEnabled()));
                        publish(String.format("  PWM Period:    %d  (%.1f kHz)",
                            pwm.getPeriod(), pwm.getFrequencyHz() / 1000.0));
                        publish(String.format("  PWM PulseWidth:%d  (%.1f%% duty)",
                            pwm.getPulseWidth(), pwm.getDutyCyclePercent()));
                        Integer calcCurrent = pwm.calculateCurrentMa(info.getMinCurrentMa(), info.getMaxCurrentMa());
                        publish(String.format("  Calculated Current: %s mA",
                            calcCurrent != null ? calcCurrent : "N/A"));
                    } catch (Exception e) {
                        publish("  Error: " + e.getMessage());
                    }
                    publish("");
                }
                return null;
            }
            @Override
            protected void process(List<String> chunks) {
                for (String chunk : chunks) statusArea.append(chunk + "\n");
            }
            @Override
            protected void done() {
                try { get(); statusArea.append("Read complete.\n"); }
                catch (Exception e) { statusArea.append("Error: " + e.getMessage() + "\n"); }
                statusDialog.pack();
            }
        };

        worker.execute();
        statusDialog.setVisible(true);
    }

    // -------------------------------------------------------------------------
    // Write operations
    // -------------------------------------------------------------------------

    private void writeAllDrivers() {
        totalDrivers = 0;
        successCount = 0;
        updateDriverDisplayTable();

        List<String> detectedUIDs = rfidCommunicator.getDetectedUIDs();
        if (detectedUIDs.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "No drivers detected. Please run Search first.", "No Drivers",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate inputs
        int selectedIndex = driverModelComboBox.getSelectedIndex();
        if (selectedIndex < 0) return;
        DriverModel model = driverModelManager.getDriverModels().get(selectedIndex);

        String currentStr = driverOutputCurrentField.getText().replaceAll("[^0-9]", "");
        if (currentStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a valid target current.", "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int targetCurrentMa = Integer.parseInt(currentStr);

        String minStr = voutMinField.getText().replaceAll("[^0-9]", "");
        String maxStr = voutMaxField.getText().replaceAll("[^0-9]", "");
        if (minStr.isEmpty() || maxStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter Min and Max Current values.", "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int minCurrentMa = Integer.parseInt(minStr);
        int maxCurrentMa = Integer.parseInt(maxStr);
        if (minCurrentMa >= maxCurrentMa) {
            JOptionPane.showMessageDialog(this, "Min Current must be less than Max Current.", "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String version = versionField.getText().trim();
        if (version.isEmpty() || version.length() > 5) {
            JOptionPane.showMessageDialog(this, "Version must be 1-5 characters (e.g. 01.00).", "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String factoryId = factoryIdField.getText().trim();
        if (factoryId.length() != 2) {
            JOptionPane.showMessageDialog(this, "Factory ID must be exactly 2 ASCII characters.", "Invalid Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String mfgDate = buildMfgDate();
        if (mfgDate == null) return;

        for (String uid : detectedUIDs) {
            try {
                rfidCommunicator.initializeTag(uid, model.getModelNumber(), version, mfgDate,
                    factoryId, minCurrentMa, maxCurrentMa, targetCurrentMa);
                String status = rfidCommunicator.verifyTagInitialization(uid,
                    model.getModelNumber(), version, mfgDate,
                    factoryId, minCurrentMa, maxCurrentMa, targetCurrentMa);
                totalDrivers++;
                if ("Success".equals(status)) successCount++;
                archiveManager.appendOperationData(uid, model.getModelNumber(), version,
                    targetCurrentMa, 0.0, 0.0, mfgDate, status, "Write All");
                addTableEntry(uid, model.getModelNumber(), version, factoryId, mfgDate, targetCurrentMa, status);
            } catch (Exception e) {
                totalDrivers++;
                NLM0011Logger.error("Write failed for UID " + uid, e);
                addTableEntry(uid, model.getModelNumber(), version, factoryId, mfgDate, targetCurrentMa, "Error");
            }
        }

        if (successCount > 0) {
            JOptionPane.showMessageDialog(this,
                String.format("Successfully Configured %d Driver(s)", successCount),
                "Write Complete", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // -------------------------------------------------------------------------
    // Auto Mode
    // -------------------------------------------------------------------------

    private void startAutoMode() {
        if (autoModeTimer != null && autoModeTimer.isRunning()) return;
        isAutoModeRunning = true;
        processedUIDs.clear();
        totalDrivers = 0;
        updateDriverDisplayTable();
        initializeAutoModeDialog();
        autoModeDialog.setVisible(true);
        blinkTimer.start();
        countdownTimer.start();
        autoModeTimer = new Timer(2000, e -> performAutoModeOperation());
        autoModeTimer.start();
        startAutomodeBtn.setEnabled(false);
        stopAutomodeBtn.setEnabled(true);
        automodeStatusLabel.setText("Automode Status: Active");
        automodeStatusLabel.setForeground(Color.GREEN);
    }

    private void stopAutoMode() {
        if (autoModeTimer != null) { autoModeTimer.stop(); autoModeTimer = null; }
        if (countdownTimer != null) { countdownTimer.stop(); countdownTimer = null; }
        if (blinkTimer != null) { blinkTimer.stop(); blinkTimer = null; }
        isAutoModeRunning = false;
        if (totalDrivers > 0) {
            JOptionPane.showMessageDialog(this,
                String.format("Successfully Configured %d Driver(s)", successCount),
                "Auto Mode Complete", JOptionPane.INFORMATION_MESSAGE);
        }
        if (enableProgrammingScreenBtn.isSelected()) startAutomodeBtn.setEnabled(true);
        stopAutomodeBtn.setEnabled(false);
        automodeStatusLabel.setText("Automode Status: Not Active");
        automodeStatusLabel.setForeground(Color.BLACK);
        if (autoModeDialog != null) { autoModeDialog.dispose(); autoModeDialog = null; }
        processedUIDs.clear();
        totalDrivers = 0;
        countdownSeconds = 30;
    }

    private void initializeAutoModeDialog() {
        autoModeDialog = new JDialog(this, "Auto Mode Status", false);
        autoModeDialog.setLayout(new BorderLayout(10, 10));
        autoModeDialog.setSize(300, 200);
        autoModeDialog.setLocationRelativeTo(this);

        JPanel mainPanel = new JPanel(new GridLayout(4, 1, 5, 5));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        statusLabel = new JLabel("AUTO MODE ACTIVE", JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(Color.RED);

        timerLabel = new JLabel("Time Remaining: 30s", JLabel.CENTER);
        timerLabel.setFont(DATA_FONT);

        countLabel = new JLabel("Drivers Processed: 0", JLabel.CENTER);
        countLabel.setFont(DATA_FONT);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        JButton continueBtn = new JButton("Continue");
        JButton stopBtn = new JButton("Stop");
        continueBtn.addActionListener(e -> resetTimer());
        stopBtn.addActionListener(e -> { stopAutoMode(); if (autoModeDialog != null) autoModeDialog.dispose(); });
        buttonPanel.add(continueBtn);
        buttonPanel.add(stopBtn);

        mainPanel.add(statusLabel);
        mainPanel.add(timerLabel);
        mainPanel.add(countLabel);
        mainPanel.add(buttonPanel);
        autoModeDialog.add(mainPanel);

        blinkTimer = new Timer(500, e -> {
            statusLabel.setForeground(statusLabel.getForeground() == Color.RED ? Color.BLACK : Color.RED);
        });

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
        if (countdownTimer != null && !countdownTimer.isRunning()) countdownTimer.start();
    }

    private void handleTimeout() {
        if (countdownTimer != null) countdownTimer.stop();
        if (processedUIDs.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Auto Mode Stopped - No Drivers Detected/Configured",
                "Auto Mode Complete", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this,
                String.format("Successfully Configured %d Driver(s)", successCount),
                "Auto Mode Complete", JOptionPane.INFORMATION_MESSAGE);
        }
        stopAutoMode();
        if (autoModeDialog != null) { autoModeDialog.dispose(); autoModeDialog = null; }
    }

    private void performAutoModeOperation() {
        try {
            rfidCommunicator.performInventory();
            List<String> uids = rfidCommunicator.getDetectedUIDs();
            if (uids.isEmpty()) return;

            List<String> unprocessedUIDs = new ArrayList<>();
            for (String uid : uids) {
                if (!processedUIDs.contains(uid)) unprocessedUIDs.add(uid);
            }
            if (unprocessedUIDs.isEmpty()) return;

            int selectedIndex = driverModelComboBox.getSelectedIndex();
            if (selectedIndex < 0) return;
            DriverModel model = driverModelManager.getDriverModels().get(selectedIndex);
            int targetCurrentMa = Integer.parseInt(driverOutputCurrentField.getText().replaceAll("[^0-9]", ""));
            int minCurrentMa    = Integer.parseInt(voutMinField.getText().replaceAll("[^0-9]", ""));
            int maxCurrentMa    = Integer.parseInt(voutMaxField.getText().replaceAll("[^0-9]", ""));
            String version   = versionField.getText().trim();
            String factoryId = factoryIdField.getText().trim();
            String mfgDate   = mfgDateCodeForAutoMode;

            if (processedUIDs.isEmpty()) {
                totalDrivers = 0;
                successCount = 0;
                updateDriverDisplayTable();
            }

            for (String uid : unprocessedUIDs) {
                try {
                    rfidCommunicator.initializeTag(uid, model.getModelNumber(), version, mfgDate,
                        factoryId, minCurrentMa, maxCurrentMa, targetCurrentMa);
                    String status = rfidCommunicator.verifyTagInitialization(uid,
                        model.getModelNumber(), version, mfgDate,
                        factoryId, minCurrentMa, maxCurrentMa, targetCurrentMa);
                    processedUIDs.add(uid);
                    totalDrivers++;
                    if ("Success".equals(status)) {
                        successCount++;
                        countLabel.setText("Drivers Processed: " + successCount);
                    }
                    addTableEntry(uid, model.getModelNumber(), version, factoryId, mfgDate, targetCurrentMa, status);
                    archiveManager.appendOperationData(uid, model.getModelNumber(), version,
                        targetCurrentMa, 0.0, 0.0, mfgDate, status, "Auto Mode");
                } catch (Exception e) {
                    processedUIDs.add(uid);
                    totalDrivers++;
                    addTableEntry(uid, model.getModelNumber(), version, factoryId, mfgDate, targetCurrentMa, "Error");
                    NLM0011Logger.error("Auto mode write failed for UID " + uid, e);
                }
            }
            resetTimer();
        } catch (Exception ex) {
            NLM0011Logger.error("Auto mode operation error", ex);
        }
    }

    // -------------------------------------------------------------------------
    // Table display (write)
    // -------------------------------------------------------------------------

    /** Centers string s within a fixed-width field for monospace table columns. */
    private static String center(String s, int width) {
        if (s == null) s = "";
        int len = s.length();
        if (len >= width) return s;
        int leftPad  = (width - len) / 2;
        int rightPad = width - len - leftPad;
        StringBuilder sb = new StringBuilder(width);
        for (int i = 0; i < leftPad;  i++) sb.append(' ');
        sb.append(s);
        for (int i = 0; i < rightPad; i++) sb.append(' ');
        return sb.toString();
    }

    private void updateDriverDisplayTable() {
        String header = String.format(
            "%-16s %-15s %s %s %s %s %s\n",
            "UID", "Model",
            center("Ver",        7),
            center("FactID",     8),
            center("MfgDate",   12),
            center("Curr(mA)",  11),
            center("Status",    10));
        String separator = new String(new char[85]).replace('\0', '-') + "\n";

        StringBuilder table = new StringBuilder();
        table.append("\n");
        table.append("                         Driver Configuration Data\n");
        table.append("Time:                    Date: ").append(dateFormat.format(new Date())).append("\n");
        table.append(separator);
        table.append(header);
        table.append(separator);

        driversDetectedList.setFont(monospaceFont);
        driversDetectedList.setText(table.toString());
    }

    private void addTableEntry(String uid, String modelNumber, String version,
            String factoryId, String mfgDate, int currentMa, String status) {
        String content = driversDetectedList.getText();
        String[] lines = content.split("\n", -1);
        if (lines.length >= 3) {
            lines[2] = String.format(" Time: %s          Date: %-14s Total Drivers: %d    Successful Writes: %d",
                new SimpleDateFormat("HH:mm:ss").format(new Date()),
                dateFormat.format(new Date()), totalDrivers, successCount);
        }

        String displayStatus = status;
        if ("Failed".equals(status) || "Error".equals(status)
                || status.startsWith("Failed") || status.startsWith("Error")) {
            displayStatus = status + "***";
        }

        String entry = String.format("%-16s %-15s %s %s %s %s %s\n",
            uid, modelNumber,
            center(version,               7),
            center(factoryId,             8),
            center(mfgDate,              12),
            center(String.valueOf(currentMa), 11),
            center(displayStatus,        10));

        driversDetectedList.setText(String.join("\n", lines));
        driversDetectedList.append(entry);
    }

    // -------------------------------------------------------------------------
    // Table display (read)
    // -------------------------------------------------------------------------

    private void updateDriverDisplayTableRead() {
        String header = String.format(
            "%-16s %-15s %s %s %s %s\n",
            "UID", "Model",
            center("Ver",        7),
            center("FactID",     8),
            center("MfgDate",   12),
            center("Curr(mA)",  11));
        String separator = new String(new char[75]).replace('\0', '-') + "\n";

        StringBuilder table = new StringBuilder();
        table.append("\n");
        table.append("                   Driver Configuration Data\n");
        table.append("Time:                   Date: ").append(dateFormat.format(new Date())).append("\n");
        table.append(separator);
        table.append(header);
        table.append(separator);

        driversDetectedList.setFont(monospaceFont);
        driversDetectedList.setText(table.toString());
    }

    private void addTableEntryRead(String uid, String model, String version,
            String factoryId, String mfgDate, int currentMa) {
        String content = driversDetectedList.getText();
        String[] lines = content.split("\n", -1);
        if (lines.length >= 3) {
            lines[2] = String.format(" Time: %s       Date: %-25s Total Drivers: %d",
                new SimpleDateFormat("HH:mm:ss").format(new Date()),
                dateFormat.format(new Date()), totalDrivers);
        }

        String entry = String.format("%-16s %-15s %s %s %s %s\n",
            uid, model,
            center(version,               7),
            center(factoryId,             8),
            center(mfgDate,              12),
            center(String.valueOf(currentMa), 11));

        driversDetectedList.setText(String.join("\n", lines));
        driversDetectedList.append(entry);
    }

    // -------------------------------------------------------------------------
    // Print / Save
    // -------------------------------------------------------------------------

    private void setupPrintSaveDialog() {
        JDialog printDialog = new JDialog(this, "Save/Print Configuration Data", true);
        printDialog.setLayout(new BorderLayout(10, 10));

        String[] columnNames = {"UID", "Model", "Version", "FactID", "Mfg Date", "Current (mA)", "Status"};
        DefaultTableModel tableModel = new DefaultTableModel(columnNames, 0);

        String[] textLines = driversDetectedList.getText().split("\n");
        for (String line : textLines) {
            if (line.length() >= 4 && line.substring(0, 4).equals("E002")) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length >= 6) {
                    Object[] rowData = new Object[7];
                    rowData[0] = parts[0];
                    rowData[1] = parts.length > 1 ? parts[1] : "";
                    rowData[2] = parts.length > 2 ? parts[2] : "";
                    rowData[3] = parts.length > 3 ? parts[3] : "";
                    rowData[4] = parts.length > 4 ? parts[4] : "";
                    rowData[5] = parts.length > 5 ? parts[5] : "";
                    rowData[6] = parts.length > 6 ? parts[6] : "";
                    tableModel.addRow(rowData);
                }
            }
        }

        JTextArea previewArea = new JTextArea(20, 80);
        previewArea.setFont(monospaceFont);
        previewArea.setEditable(false);
        previewArea.setText(driversDetectedList.getText());

        JPanel headerPnl = new JPanel(new GridLayout(2, 1));
        JLabel titleLbl = new JLabel("Driver Configuration Data", JLabel.CENTER);
        JLabel dateLbl = new JLabel(String.format("Date: %-25s Total: %d   OK: %d",
            dateFormat.format(new Date()), totalDrivers, successCount), JLabel.CENTER);
        headerPnl.add(titleLbl);
        headerPnl.add(dateLbl);

        JPanel bp = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveBtn  = new JButton("Save");
        JButton printBtn = new JButton("Print");
        JButton closeBtn = new JButton("Close");
        saveBtn.addActionListener(e -> saveTableData(new JTable(tableModel)));
        printBtn.addActionListener(e -> printMonospaceContent(previewArea, headerPnl));
        closeBtn.addActionListener(e -> printDialog.dispose());
        bp.add(saveBtn); bp.add(printBtn); bp.add(closeBtn);

        printDialog.add(new JScrollPane(previewArea), BorderLayout.CENTER);
        printDialog.add(bp, BorderLayout.SOUTH);
        printDialog.pack();
        printDialog.setLocationRelativeTo(this);
        printDialog.setVisible(true);
    }

    private void saveTableData(JTable table) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Configuration Data");
        fc.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Text Files (*.txt)", "txt"));
        fc.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        fc.setSelectedFile(new File("driver_config_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".txt"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fc.getSelectedFile();
            try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
                writer.write(driversDetectedList.getText());
                JOptionPane.showMessageDialog(this,
                    "Saved to:\n" + file.getAbsolutePath(), "Save Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error saving: " + ex.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void printMonospaceContent(JTextArea textArea, JPanel headerPanel) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;
            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            headerPanel.print(graphics);
            double headerHeight = headerPanel.getPreferredSize().getHeight();
            g2d.translate(0, headerHeight + 20);
            Font printFont = new Font(Font.MONOSPACED, Font.PLAIN, 10);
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
                JOptionPane.showMessageDialog(this, "Error printing: " + ex.getMessage(),
                    "Print Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveResults(String content) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Read Results");
        fc.setSelectedFile(new File("st25dv_read_results.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (java.io.PrintWriter writer = new java.io.PrintWriter(fc.getSelectedFile())) {
                writer.print(content);
                JOptionPane.showMessageDialog(this,
                    "Saved to:\n" + fc.getSelectedFile().getAbsolutePath(),
                    "Save Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving: " + ex.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private String convertToCSV(String content) {
        StringBuilder csv = new StringBuilder();
        String[] lines = content.split("\n");
        if (lines.length > 0) csv.append("\"").append(lines[0].trim()).append("\"\n");
        if (lines.length > 1) csv.append("\"").append(lines[1].trim()).append("\"\n\n");
        boolean isHeader = true;
        for (String line : lines) {
            if (line.trim().isEmpty() || line.contains("--")) continue;
            if (isHeader) {
                csv.append(String.join(",", line.trim().split("\\s+"))).append("\n");
                isHeader = false;
            } else {
                String[] fields = line.trim().split("\\s+");
                if (fields.length >= 6) csv.append(String.join(",", fields)).append("\n");
            }
        }
        return csv.toString();
    }

    private void saveConfigurationData(String content) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Configuration Data");
        fc.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Text Files (*.txt)", "txt"));
        fc.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        fc.setSelectedFile(new File("driver_config_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".txt"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fc.getSelectedFile();
            String ext = fc.getFileFilter().getDescription().contains("CSV") ? ".csv" : ".txt";
            if (!file.getName().toLowerCase().endsWith(ext)) file = new File(file.getAbsolutePath() + ext);
            try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
                writer.write(ext.equals(".csv") ? convertToCSV(content) : content);
                JOptionPane.showMessageDialog(this, "Saved to:\n" + file.getAbsolutePath(),
                    "Save Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error saving: " + ex.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveConfigurationData() {
        saveConfigurationData(driversDetectedList.getText());
    }

    // -------------------------------------------------------------------------
    // UI state helpers
    // -------------------------------------------------------------------------

    private void setRightPanelEnabled(boolean enabled) {
        driversDetectedList.setEnabled(enabled);
        searchDriversBtn.setEnabled(enabled);
        readSelectedDriversBtn.setEnabled(enabled);
        writeAllDriversBtn.setEnabled(enabled);
        startAutomodeBtn.setEnabled(enabled);
        stopAutomodeBtn.setEnabled(enabled);
        printWriteSummaryBtn.setEnabled(enabled);
        changeFolderBtn.setEnabled(enabled);
        automodeStatusLabel.setEnabled(enabled);
        if (!enabled) {
            driversDetectedList.setText("");
            automodeStatusLabel.setText("Automode Status: Not Active");
            stopAutoMode();
        }
    }

    private void setLeftPanelEnabled(boolean enabled) {
        driverModelComboBox.setEnabled(enabled);
        driverOutputCurrentField.setEnabled(enabled);
        voutMinField.setEnabled(enabled);
        voutMaxField.setEnabled(enabled);
        versionField.setEnabled(enabled);
        factoryIdField.setEnabled(enabled);
        dateYearField.setEnabled(enabled);
        dateMonthField.setEnabled(enabled);
        dateDayField.setEnabled(enabled);
    }

    private void loadLogo() {
        try {
            String projectPath = System.getProperty("user.dir");
            File logoFile = new File(projectPath + File.separator + "resources" + File.separator + "company_logo.png");
            System.out.println("Attempting to load logo from: " + logoFile.getAbsolutePath());
            if (logoFile.exists()) {
                ImageIcon icon = new ImageIcon(logoFile.getAbsolutePath());
                Image img = icon.getImage().getScaledInstance(240, 60, Image.SCALE_SMOOTH);
                logoLabel.setIcon(new ImageIcon(img));
            } else {
                logoLabel.setText("GRE Logo");
            }
        } catch (Exception e) {
            logoLabel.setText("GRE Logo");
        }
    }

    private void updateEnableProgrammingScreenButton() {
        if (enableProgrammingScreenBtn.isSelected()) {
            enableProgrammingScreenBtn.setText("Disable Programming Screen");
            enableProgrammingScreenBtn.setBackground(new Color(0, 255, 0));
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
                "The Programming Screen is still active. Exit anyway?",
                "Confirm Exit", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (result == JOptionPane.OK_OPTION) System.exit(0);
        } else {
            System.exit(0);
        }
    }

    private void loadDriverModels() {
        if (driverModelComboBox == null || driverModelManager == null) return;
        driverModelComboBox.removeAllItems();
        List<DriverModel> models = driverModelManager.getDriverModels();
        if (models.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "No driver models available. Please check the CSV file.",
                "Warning", JOptionPane.WARNING_MESSAGE);
        } else {
            for (DriverModel m : models) driverModelComboBox.addItem(m.getModelNumber());
            if (driverModelComboBox.getItemCount() > 0) {
                driverModelComboBox.setSelectedIndex(0);
                updateDriverInfo();
            }
        }
    }

    private void updateDriverInfo() {
        int selectedIndex = driverModelComboBox.getSelectedIndex();
        if (selectedIndex >= 0) {
            DriverModel selectedModel = driverModelManager.getDriverModels().get(selectedIndex);
            driverOutputCurrentField.setText(String.valueOf(selectedModel.getMaxCurrent()));
            voutMinField.setText(String.valueOf(selectedModel.getMinCurrent()));
            voutMaxField.setText(String.valueOf(selectedModel.getMaxCurrent()));
        }
    }

    private JDialog createStatusDialog(String title) {
        JDialog dialog = new JDialog(this, title, false);
        JTextArea textArea = new JTextArea(20, 50);
        textArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(textArea);
        JPanel bp = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveBtn  = new JButton("Save Results");
        JButton closeBtn = new JButton("Close");
        saveBtn.addActionListener(e -> saveResults(textArea.getText()));
        closeBtn.addActionListener(e -> dialog.dispose());
        bp.add(saveBtn); bp.add(closeBtn);
        dialog.getContentPane().setLayout(new BorderLayout());
        dialog.getContentPane().add(scrollPane, BorderLayout.CENTER);
        dialog.getContentPane().add(bp, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        return dialog;
    }

    private boolean isEmptyBlock(byte[] block) {
        if (block == null || block.length == 0) return true;
        boolean allZeros = true, allFF = true;
        for (byte b : block) {
            if (b != 0)         allZeros = false;
            if (b != (byte)0xFF) allFF = false;
        }
        return allZeros || allFF;
    }

    private List<String> getSelectedUIDs() {
        List<String> selectedUIDs = new ArrayList<>();
        String selectedText = driversDetectedList.getSelectedText();
        if (selectedText != null && !selectedText.isEmpty()) {
            for (String line : selectedText.split("\n")) {
                if (line.startsWith("UID: ")) selectedUIDs.add(line.substring(5).trim());
            }
        }
        if (selectedUIDs.isEmpty()) return rfidCommunicator.getDetectedUIDs();
        return selectedUIDs;
    }

    private String bytesToHex(byte[] bytes) {
        if (bytes == null) return "null";
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02X", b));
        return sb.toString();
    }

    private void updateTotalDriversCount() {
        String content = driversDetectedList.getText();
        int caretPosition = driversDetectedList.getCaretPosition();
        String[] lines = content.split("\n", -1);
        if (lines.length >= 2) {
            lines[1] = String.format("%-45s %35s",
                "Date: " + dateFormat.format(new Date()),
                "Total Drivers: " + totalDrivers);
            driversDetectedList.setText(String.join("\n", lines));
            driversDetectedList.setCaretPosition(caretPosition);
        }
    }

    // -------------------------------------------------------------------------
    // Entry point
    // -------------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            RFIDDriverProgrammingUtility frame = new RFIDDriverProgrammingUtility();
            frame.setVisible(true);
        });
    }
}
