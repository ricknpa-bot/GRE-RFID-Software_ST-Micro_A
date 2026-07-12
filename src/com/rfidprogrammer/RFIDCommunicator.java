package com.rfidprogrammer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.feig.FeHexConvert;
import de.feig.FeIscProtocol;
import de.feig.Fedm;
import de.feig.FedmException;
import de.feig.FedmIscReader;
import de.feig.FEDM.Core.IHmTableGroup;
import de.feig.FEDM.Core.ILogGroup;
import de.feig.FEDM.Core.ILogListener;
import de.feig.FEDM.Core.ReaderModule;
import de.feig.FEDM.Core.ReaderCommand.ReaderCommand;


public class RFIDCommunicator implements ILogListener {
    private ReaderModule reader = null;
    private String UIDStr = "0000000000000000";
    private String UIDStrRev = "0000000000000000";
    private List<String> detectedUIDs = new ArrayList<>();
    private DriverModelManager driverModelManager;
    //private int modeIdx = MODE_ADDRESSED;  // Default to addressed mode
    private byte ISO_15693_Mode = 0x09; 
    
    
    private boolean useDataModulation = true;  // Add this field at class level

    public void setDataModulation(boolean enabled) {
        useDataModulation = enabled;
        if (enabled) {
            ISO_15693_Mode = (byte)(ISO_15693_Mode | 0x02);  // Add 10% modulation
        } else {
            ISO_15693_Mode = (byte)(ISO_15693_Mode & ~0x02); // Remove 10% modulation
        }
        System.out.println("Data modulation set to: " + (enabled ? "10%" : "100%"));
        NLM0011Logger.debug("ISO_15693_Mode set to: 0x" + String.format("%02X", ISO_15693_Mode));
    }
    
    
    private static final int ACCESS_CODE_1 = 0x12345678; // Example access code, change as needed
    private static final int MODULE_MFG_START_BLOCK = 0x04;  // Start of manufacturer area
    private static final int MODULE_MFG_END_BLOCK = 0x0B;   // End of manufacturer area
    private static final byte MANUFACTURER_ACCESS_CODE_BLOCK = 0x0C;
    private static final int MANUFACTURER_ACCESS_CODE = 0x12345678;
    private static final String DEBUG_MANUFACTURING_INFO = "Manufacturing Info (Block 08H): ";
    private static final String DEBUG_DATE_CODE = "Date Code: ";
    private static final String DEBUG_MEMO = "Memo: ";
    
    
    public class ManufacturingInfo {
        private final String dateCode;
        private final String memo;
        
        public ManufacturingInfo(String dateCode, String memo) {
            this.dateCode = dateCode;
            this.memo = memo;
        }
        
        public String getDateCode() { return dateCode; }
        public String getMemo() { return memo; }
    }
    
    
    
    private String reverseUID(String uid) {
        StringBuilder reversed = new StringBuilder();
        for (int j = 0; j < 15; j = j + 2) {
            reversed.append(uid.substring(14 - j, 16 - j));
        }
        return reversed.toString();
    }
    
   
    
    public RFIDCommunicator(DriverModelManager driverModelManager) {
        this.driverModelManager = driverModelManager;
        try {
            reader = new ReaderModule();
            reader.IHmTable.setSize(128); // max. 100 Tags per Inventory
            reader.ILog.addProtocolEventListener(this, ILogGroup.EventID.TRANSCEIVE_AS_STRING);

            // Initialize UID with empty content
            UIDStr = "0000000000000000";
            UIDStrRev = new StringBuilder(UIDStr).reverse().toString();
        } catch (Exception e) {
            throw new RuntimeException("Error initializing RFID reader: " + e.getMessage(), e);
        }
    }
    
    
         
    public RFIDCommunicator() {
        try {
            reader = new ReaderModule();
            reader.IHmTable.setSize(128); // max. 100 Tags per Inventory
            reader.ILog.addProtocolEventListener(this, ILogGroup.EventID.TRANSCEIVE_AS_STRING);

            // Initialize UID with empty content
            UIDStr = "0000000000000000";
            UIDStrRev = new StringBuilder(UIDStr).reverse().toString();
        } catch (Exception e) {
            throw new RuntimeException("Error initializing RFID reader: " + e.getMessage(), e);
        }
    }

    @Override
    public void onNewReaderProtocol(int direction, String readerProtocol) {
        System.out.println("Reader Protocol: " + readerProtocol);
    }
    
    public void openUSBPort() throws Exception {
        closeConnection();
        reader.IPort.connectUSB(0);
        System.out.println("USB Port connected");

        reader.IInfo.readReaderInfo();  
        System.out.println("Reader Info: " + reader.IInfo.getReaderName());

        reader.ICfg.readCompleteConfiguration(false);
        
        // Single configuration call
        configureReaderCFG4(true);

        try {
            reader.ICfg.setConfigPara("AirInterface.Power", (byte)255, false);
        } catch (Exception e) {
            System.out.println("Note: RF Power setting not supported on this reader");
        }

        reader.ILog.enableLogging(true);
    }
    
    public void configureReader() throws Exception {
        configureReaderCFG4(true);
    }     

    public boolean performSelfTest() {
        try {
            if (!isReaderConnected()) {
                System.out.println("Reader not connected");
                return false;
            }
            String inventoryResult = performInventory();
            if (inventoryResult.equals("No tags found")) {
                System.out.println("No tags detected during self-test");
                return false;
            }
            System.out.println("Self-test passed: Reader connected and tags detected");
            return true;
        } catch (Exception e) {
            System.out.println("Self-test failed: " + e.getMessage());
            return false;
        }
    }
    
    public void closeConnection() {
        try {
            if (reader != null && reader.IPort.isConnected()) {
                reader.IPort.disConnect();
            }
        } catch (Exception e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }

    public void performRFReset() throws Exception {
        if (reader != null && reader.IPort.isConnected()) {
            reader.ICmd.sendProtocol((byte) 0x69);
            System.out.println("RF Reset performed");
        } else {
            throw new Exception("Reader not connected. Cannot perform RF Reset.");
        }
    }

    
    
    
    
    
    public String performInventory() throws Exception {
        performRFReset(); // Reset the RF interface
        System.out.println("Performing inventory...");
        reader.IHmTable.reset(); // Reset the internal table before inventory
        reader.ICmd.setCommandPara(ReaderCommand._0xB0.SUB_COMMAND, (byte) 0x01);
        reader.ICmd.setCommandPara(ReaderCommand._0xB0.SubCmd._0x01.Req.MODE, (byte) 0x00);

        int back = reader.ICmd.sendProtocol((byte) 0xB0); // Send inventory command

        if (back == 0x00) { // Command executed successfully
            StringBuilder result = new StringBuilder();
            detectedUIDs.clear();

            UIDStr = "0000000000000000";  // Reset current UID
            UIDStrRev = "0000000000000000";  // Reset reversed UID
            boolean validTagsFound = false;

            // Process detected tags
            for (int idx = 0; idx < reader.IHmTable.getLength(); idx++) {
                IHmTableGroup.HmTableItem item = reader.IHmTable.getItemByIndex(idx);
                if (item != null) {
                    String uid = item.getIDD();

                    // Check if the UID matches the valid pattern
                    if (uid.substring(0, 6).matches("E005B[9810]")) {
                        result.append("UID: ").append(uid).append("\n");
                        detectedUIDs.add(uid);
                        validTagsFound = true;

                        // Set the first detected UID as the current UID
                        if (UIDStr.equals("0000000000000000")) {
                            updateUID(uid, false);
                        }
                    } else {
                        result.append("Unsupported TAG; UID: ").append(uid).append("\n");
                    }
                }
            }

            if (reader.IHmTable.getLength() == 0) {
                // No tags detected at all
                return "No Drivers Detected - Make sure to place drivers on RFID reader surface";
            } else if (!validTagsFound) {
                // Tags detected but none are valid
                return "Invalid Drivers Detected - Make sure to place only drivers of correct brand/model on RFID reader surface";
            }

            // Valid tags detected
            return result.toString().trim();

        } else if (isNoTagsError(back)) {
            // Interpret specific error code as no tags detected
            return "No Drivers Detected - Make sure to place drivers on RFID reader surface";
        } else if (isInvalidTagsError(back)) {
            // Interpret specific error code as invalid tags detected
            return "Invalid Drivers Detected - Make sure to place only drivers of correct brand/model on RFID reader surface";
        } else {
            // Command failed with other errors, throw an exception
            throw new Exception(reader.getReaderImpl().getErrorText(back));
        }
    }

    /**
     * Helper method to identify if the error code corresponds to "No Tags Detected".
     */
    private boolean isNoTagsError(int errorCode) {
        // Replace with actual error codes or conditions for "No Tags Detected"
        return errorCode == 0x01 || errorCode == 0x95; // Example error codes
    }

    /**
     * Helper method to identify if the error code corresponds to "Invalid Tags Detected".
     */
    private boolean isInvalidTagsError(int errorCode) {
        // Replace with actual error codes or conditions for "Invalid Tags Detected"
        return errorCode == 0x02; // Example error code
    }


        
    
    public boolean isReaderConnected() {
        return reader != null && reader.IPort.isConnected();
    }

   
    
       
    public byte[] readSingleBlock(String uid, byte address) throws Exception {
        // Change this line - check the passed uid parameter instead of UIDStr
        if (uid == null || uid.isEmpty() || uid.equals("0000000000000000")) {
            throw new NLM0011ErrorCode(0, "Unsupported TAG or unknown UID; Please issue Inventory command first!");
        }

        try {
            FedmIscReader iscReader = reader.getReaderImpl();
            FeIscProtocol localFeIscProtocol = new FeIscProtocol();

            // Get reversed UID for this specific read operation
            String uidRev = reverseUID(uid);  // Add this line

            // Modify this section to use the reversed version of the passed UID
            String cmd = "02"           // STX
                + "0017"               // ALENGTH w UID
                + "FF"                 // COM-ADR
                + "BF"                 // CMD (Reader)
                + "01"                 // Mode 1: read request
                + "0038"              // RSP-length
                + "0000"              // RSP-delay
                + "22"                // flags: addressed, high data-rate, single sub-carrier
                + "20"                // ReadSingleBlock command
                + uidRev              // Use uidRev instead of UIDStrRev
                + String.format("%02X", address);

            

            // Send command and verify response
            String response = iscReader.sendTransparent(cmd, true);
            if (response == null || response.isEmpty()) {
                throw new FedmException("No response from reader", Fedm.ERROR_NO_DATA);
            }

            // Process response
            localFeIscProtocol.recProtocol = FeHexConvert.hexStringToByteArray(response);
            int result = iscReader.splitRecProtocol(localFeIscProtocol);

            if (result == 0x95) {
                throw new NLM0011ErrorCode(localFeIscProtocol.recData[0]);
            }

            if (result == 0) {
            	//byte[] processResponse = processReadResponse(localFeIscProtocol, address);
            	byte[] processResponse = processReadResponse(localFeIscProtocol);
            	return processResponse;
           
            }

            throw new FedmException(iscReader.getErrorText(Fedm.ERROR_NO_DATA), 
                                   Fedm.ERROR_NO_DATA);
        } catch (Exception e) {
            System.err.println("Error during read operation: " + e.getMessage());
            throw e;
        }
        
    }

   
    
        
    private byte[] processReadResponse(FeIscProtocol protocol) {
        byte[] data = new byte[4];
        for (int j = 4; j >= 1; j--) {
            data[4-j] = (byte) protocol.recData[j];
        }
        
        // Debug output showing byte values separately
        System.out.printf("Raw read data (bytes 3,2,1,0): 0x%02X %02X %02X %02X\n", 
            data[3], data[2], data[1], data[0]);
        
        return data;
    }
 
    public NLM0011CLOTable readCLOTable(String uid) throws Exception {
        try {
            System.out.println("Starting CLO table read for UID: " + uid);
            
            // Try to read each block with error catching
            byte[] block0B = null;
            byte[] block02 = null;
            byte[] block01 = null;
            byte[] block00 = null;
            
            try {
                block0B = readSingleBlock(uid, (byte) 0x0B);
                System.out.println("DEBUG CLO READ - Block 0B (raw): 0x" + 
                    bytesToHex(block0B));
            } catch (Exception e) {
                System.err.println("Failed to read block 0B: " + e.getMessage());
            }

            try {
                block02 = readSingleBlock(uid, (byte) 0x02);
                System.out.println("DEBUG CLO READ - Block 02 (raw): 0x" + 
                    bytesToHex(block02));
            } catch (Exception e) {
                System.err.println("Failed to read block 02: " + e.getMessage());
            }

            try {
                block01 = readSingleBlock(uid, (byte) 0x01);
                System.out.println("DEBUG CLO READ - Block 01 (raw): 0x" + 
                    bytesToHex(block01));
            } catch (Exception e) {
                System.err.println("Failed to read block 01: " + e.getMessage());
            }

            try {
                block00 = readSingleBlock(uid, (byte) 0x00);
                System.out.println("DEBUG CLO READ - Block 00 (raw): 0x" + 
                    bytesToHex(block00));
            } catch (Exception e) {
                System.err.println("Failed to read block 00: " + e.getMessage());
            }

            // Print detailed block read status
            System.out.println("Block read status:");
            System.out.println("Block 0B (PWM Period): " + (block0B != null ? "Success - 0x" + bytesToHex(block0B) : "Failed"));
            System.out.println("Block 02 (CLO Points 1-4): " + (block02 != null ? "Success - 0x" + bytesToHex(block02) : "Failed"));
            System.out.println("Block 01 (CLO Points 5-8): " + (block01 != null ? "Success - 0x" + bytesToHex(block01) : "Failed"));
            System.out.println("Block 00 (Duty Cycle): " + (block00 != null ? "Success - 0x" + bytesToHex(block00) : "Failed"));

            // Verify access to required blocks
            if (block0B == null || block02 == null || block01 == null || block00 == null) {
                throw new Exception("Missing required blocks. Please verify access rights to Area 2 blocks.");
            }

            // Get FR bit from block 0B
            boolean frBit = (block0B[0] & 0x80) != 0;  // Bit 31
            System.out.println("FR bit value: " + frBit + " (" + (frBit ? "Falling" : "Rising") + " curve)");

            // Create dummy blocks if real ones can't be read
            if (block02 == null) block02 = new byte[4];
            if (block01 == null) block01 = new byte[4];
            if (block00 == null) block00 = new byte[4];

            return new NLM0011CLOTable(block02, block01, block00, frBit);
        } catch (Exception e) {
            System.err.println("Error in readCLOTable: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    
    
    
    public String readModelNumber(String uid) throws Exception {
        NLM0011Logger.debug("Reading model number for UID: " + uid);
        
        try {
            byte[] block04 = readSingleBlock(uid, (byte) 0x04);
            byte[] block05 = readSingleBlock(uid, (byte) 0x05);
            byte[] block06 = readSingleBlock(uid, (byte) 0x06);
            
            NLM0011Logger.debug("Model blocks raw data:");
            NLM0011Logger.debug("Block 04: 0x" + bytesToHex(block04));
            NLM0011Logger.debug("Block 05: 0x" + bytesToHex(block05));
            NLM0011Logger.debug("Block 06: 0x" + bytesToHex(block06));
            
            StringBuilder modelNumber = new StringBuilder();
            
            // Process blocks with 4-bit packed chars
            for (byte[] block : new byte[][]{block04, block05, block06}) {
                for (int i = 3; i >= 0; i--) {
                    char c1 = (char)((block[i] >> 4) & 0x0F);  // Upper 4 bits
                    char c2 = (char)(block[i] & 0x0F);         // Lower 4 bits
                    if (c1 != 0) modelNumber.append(c1);
                    if (c2 != 0) modelNumber.append(c2);
                }
            }
            
            String result = modelNumber.toString().trim();
            return result.isEmpty() ? "No Model Loaded" : result;
            
        } catch (Exception e) {
            NLM0011Logger.error("Failed to read model number", e);
            throw e;
        }
    }
    
    
     
    
    public String readVersion(String uid) throws Exception {
        try {
            byte[] block07 = readSingleBlock(uid, (byte) 0x07);
            NLM0011Logger.debug("Version block raw data: 0x" + bytesToHex(block07));

            // Read all three relevant bytes
            char letter = (char) block07[0];     // Version letter
            char point = (char) block07[1];      // Decimal point
            char number = (char) block07[2];     // Version number
            
            if (letter != 0) {
                return letter + String.valueOf(point) + number;  // Combine as "C.5"
            }
            
            return "No Version Loaded";
            
        } catch (Exception e) {
            NLM0011Logger.error("Failed to read version", e);
            throw e;
        }
    }
    
    
    // Add method to read manufacturing info
    public ManufacturingInfo readManufacturingInfo(String uid) throws Exception {
        try {
            byte[] block08 = readSingleBlock(uid, (byte)0x08);
            NLM0011Logger.debug(DEBUG_MANUFACTURING_INFO + bytesToHex(block08));
            
            StringBuilder dateCode = new StringBuilder();
            StringBuilder memo = new StringBuilder();
            
            // Read date code (first 2 bytes)
            for (int i = 0; i < 8; i++) {
                byte byteValue = block08[i/2];
                char c = (char)((byteValue >> (4 * (i % 2))) & 0xFF);
                if (c != 0) {
                    dateCode.append(c);
                }
            }
            NLM0011Logger.debug(DEBUG_DATE_CODE + dateCode.toString());
            
            // Read memo (last 2 bytes)
            for (int i = 0; i < 16; i++) {
                byte byteValue = block08[2 + i/2];
                char c = (char)((byteValue >> (4 * (i % 2))) & 0xFF);
                if (c != 0) {
                    memo.append(c);
                }
            }
            NLM0011Logger.debug(DEBUG_MEMO + memo.toString());
            
            return new ManufacturingInfo(dateCode.toString().trim(), memo.toString().trim());
            
        } catch (Exception e) {
            NLM0011Logger.error("Failed to read manufacturing info", e);
            throw e;
        }
    }



    
    

    private void processModelBlock(StringBuilder sb, byte[] block, int numBytes, byte blockNumber) {
        if (block == null) return;
        
        // Skip version block 0x07
        if (blockNumber == 0x07) {
            return;
        }
        
        for (int i = numBytes-1; i >= 0; i--) {
            char c = (char) block[i];
            if (c == 0 || c == ' ' && i == 0) continue;
            if (Character.isLetterOrDigit(c) || c == ' ' || c == '-') {
                sb.append(c);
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
 
 private void configureReaderCFG4(boolean forceReconfigure) throws Exception {
     // Only reconfigure if forced or initial setup
     if (!forceReconfigure && reader.IPort.isConnected()) {
         return;
     }
     
     // Base configuration
     int ISO_15693_Mode = 0x09;  // Base: High data-rate (0x08) + Fast Mode (0x01)
     if (useDataModulation) {
         ISO_15693_Mode += 0x02; // Add 10% modulation (0x02)
     }

     String cfg4Str = reader.getReaderImpl().sendProtocol((byte) 0x80, "04");
     String newCfg4Str = "04" + cfg4Str.substring(0, 8) + 
                         FeHexConvert.byteToHexString((byte) ISO_15693_Mode) + 
                         cfg4Str.substring(10);
     reader.getReaderImpl().sendProtocol((byte) 0x81, newCfg4Str);
     
     // Verify once
     cfg4Str = reader.getReaderImpl().sendProtocol((byte) 0x80, "04");
     System.out.println("CFG4 Configuration: " + cfg4Str);
 }

        

 private synchronized void updateUID(String uid, boolean clearIfEmpty) {
	    if (uid == null || (clearIfEmpty && uid.isEmpty())) {
	        UIDStr = "0000000000000000";
	        UIDStrRev = "0000000000000000";
	        return;
	    }
	    
	    if (uid.substring(0, 6).matches("E005B[9810]")) {
	        UIDStr = uid;
	        UIDStrRev = reverseUID(uid);
	        if (!detectedUIDs.contains(uid)) {
	            detectedUIDs.add(uid);
	        }
	    }
	}    
    
 
//Revised writeSingleBlock method to leverage Feig SDK, similar to NLM0011UI

//Aligned writeSingleBlock method, following the NLM0011UI structure and Feig SDK handling

//Further revised writeSingleBlock method with adjusted method calls for compatibility

//Exact replication of NLM0011UI's WriteSingleBlock command setup in RFIDCommunicator

 public void writeSingleBlock(byte blockAddress, byte[] data) throws Exception {
	    if (data == null || data.length != 4) {
	        throw new IllegalArgumentException("Data block must be exactly 4 bytes.");
	    }

	    // Build command
	    String cmd = "02";           // STX
	    cmd += "0013";              // ALENGTH w/o UID
	    cmd += "FF";                // COM-ADR
	    cmd += "BF";                // CMD (Reader)
	    cmd += "02";                // Mode 2: write request
	    cmd += "0018";              // RSP-length in bits
	    cmd += "0000";              // RSP-delay
	    cmd += FeHexConvert.byteToHexString((byte)ISO_15693_Mode);
	    cmd += "21";                // WriteSingleBlock command
	    cmd += FeHexConvert.byteToHexString(blockAddress);

	    
	    
	    // Reverse byte order for wire transmission
	    byte[] writeData = new byte[4];
	    writeData[0] = data[3];  // LSB last
	    writeData[1] = data[2];
	    writeData[2] = data[1];
	    writeData[3] = data[0];  // MSB first
	    
	    
	    
	    String hexData = bytesToHexString(writeData);
	    cmd += hexData;

	    // Debug logging
	    NLM0011Logger.debug(String.format(
	        "Writing to block 0x%02X - Original: 0x%s, Wire order: 0x%s",
	        blockAddress,
	        bytesToHexString(data),
	        hexData
	    ));

	    try {
	        String response = reader.getReaderImpl().sendTransparent(cmd, true);
	        FeIscProtocol protocol = new FeIscProtocol();
	        protocol.recProtocol = FeHexConvert.hexStringToByteArray(response);
	        int result = reader.getReaderImpl().splitRecProtocol(protocol);

	        if (result == 0x95) {
	            throw new Exception("Write operation failed with error code: " + 
	                protocol.recData[0]);
	        }

	        NLM0011Logger.debug("Write successful for block 0x" + 
	            String.format("%02X", blockAddress));
	            
	    } catch (Exception e) {
	        NLM0011Logger.error("Write operation failed", e);
	        throw e;
	    }
	}
 
 
 
 private String bytesToHexString(byte[] bytes) {
	    StringBuilder hex = new StringBuilder();
	    for (byte b : bytes) {
	        hex.append(String.format("%02X", b));
	    }
	    return hex.toString();
	}

	private String reverseHexString(String hex) {
	    StringBuilder reversed = new StringBuilder();
	    for (int i = hex.length() - 2; i >= 0; i -= 2) {
	        reversed.append(hex.substring(i, i + 2));
	    }
	    return reversed.toString();
	}

	
	public byte[] formatPWMPeriod(int frequency) {
	    // Calculate period value (27.12MHz / target frequency)
	    int pwmPeriod = 27120000 / frequency;  // e.g., 10kHz = 2712 (0x0A98)
	    
	    // Store in MSB to LSB order 
	    byte[] pwmData = new byte[4];
	    pwmData[0] = (byte)((pwmPeriod >> 8) & 0xFF);  // MSB (0x0A)
	    pwmData[1] = (byte)(pwmPeriod & 0xFF);         // LSB (0x98)
	    pwmData[2] = 0;
	    pwmData[3] = 0;
	    
	    return pwmData;
	}
	
	
		
	public void writeModelAndVersion(String model, String version) {
	    if (model == null || version == null || model.isEmpty() || version.isEmpty()) {
	        throw new IllegalArgumentException("Model and version cannot be null or empty");
	    }

	    NLM0011Logger.debug("Writing model: " + model + " and version: " + version);

	    try {
	        // Write model number in 4-character blocks
	        for (int i = 0; i < model.length(); i += 4) {
	            String block = model.substring(i, Math.min(i + 4, model.length()));
	            byte[] blockData = formatModelBlock(block);
	            byte blockNumber = (byte)(0x04 + (i / 4));
	            NLM0011Logger.debug(String.format("Writing block 0x%02X: %s", blockNumber, block));
	            writeSingleBlock((byte) blockNumber, blockData);
	        }

	        // Write version to block 7
	        byte[] versionData = formatModelBlock(version);
	        NLM0011Logger.debug("Writing version to block 0x07: " + version);
	        writeSingleBlock((byte) 0x07, versionData);
	        
	        NLM0011Logger.debug("Successfully wrote model and version.");
	    } catch (Exception e) {
	        NLM0011Logger.error("Failed to write model and version: " + e.getMessage(), e);
	        throw new RuntimeException("Error writing model and version", e);
	    }
	}



	
	
	private byte[] formatModelBlock(String modelPart) {
	    byte[] blockData = new byte[4];
	    if (modelPart == null || modelPart.isEmpty()) {
	        return blockData;
	    }
	    
	    // Store chars in correct order (not reversed)
	    for (int i = 0; i < Math.min(modelPart.length(), 4); i++) {
	        blockData[3-i] = (byte)modelPart.charAt(i); // Change: Store from highest byte to lowest
	    }
	    
	    return blockData;
	}



/**
 * Handles complete write process for a driver model
 * @param model Driver model from CSV
 * @param current Target current value
 * @throws Exception if write fails
 */
	
	
	
	
	
	/*public void writeDriverConfiguration(DriverModel model, int current) throws Exception {
	    // Calculate duty cycle and prepare data
		double maxDutyPercent = model.getMaxPwmDutyCycle() / 100.0;
	    double currentRatio = current / (double) model.getMaxCurrent();
	    int pwmPeriod = 27120000 / model.getPwmFrequency();
	    int targetDuty = (int)(pwmPeriod * maxDutyPercent * currentRatio);

	    // Prepare PWM period data
	    byte[] pwmData = new byte[4];
	    pwmData[0] = (byte)((pwmPeriod >> 8) & 0xFF); // MSB
	    pwmData[1] = (byte)(pwmPeriod & 0xFF);        // LSB
	    pwmData[2] = 0;
	    pwmData[3] = 0;

	    // Prepare duty cycle data
	    //byte[] dutyData = new byte[4];
	    //dutyData[2] = (byte)((targetDuty >> 8) & 0xFF);  // MSB
	    //dutyData[3] = (byte)(targetDuty & 0xFF);         // LSB
	    //dutyData[0] = 0;
	    //dutyData[1] = 0;
	    
	 // Prepare duty cycle data - corrected byte order
	    byte[] dutyData = new byte[4];
	    dutyData[0] = (byte)((targetDuty >> 8) & 0xFF);  // MSB
	    dutyData[1] = (byte)(targetDuty & 0xFF);         // LSB
	    dutyData[2] = 0;  // Preserve space for CLO data
	    dutyData[3] = 0;  // Preserve space for CLO data

	    // Write PWM period
	    writeSingleBlock((byte)0x0B, pwmData);
	    
	    // Write duty cycle
	    writeSingleBlock((byte)0x00, dutyData);

	    NLM0011Logger.debug(String.format("Writing Duty Cycle to block 0x00: MSB=0x%02X, LSB=0x%02X",
	        dutyData[2], dutyData[3]));
	
	    // Disable CLO by writing fixed values
	    byte[] cloData = new byte[4];
	    for (int i = 0; i < 4; i++) {
	        cloData[i] = (byte)((i % 2 == 0) ? 0x00 : 0x3F);  // Pattern: 00 3F 00 3F
	}
	
	    writeSingleBlock((byte)0x02, cloData);
	    NLM0011Logger.debug("CLO disabled - Block 02H written with 00 3F pattern");
	}*/
	
	
	public void writeDriverConfiguration(DriverModel model, int current) throws Exception {
	    // Calculate duty cycle and prepare data
		double maxDutyPercent = model.getMaxPwmDutyCycle() / 100.0;
	    double currentRatio = current / (double) model.getMaxCurrent();
	    int pwmPeriod = 27120000 / model.getPwmFrequency();
	    int targetDuty = (int)(pwmPeriod * maxDutyPercent * currentRatio);

	    // Prepare PWM period data
	    byte[] pwmData = new byte[4];
	    pwmData[0] = (byte)((pwmPeriod >> 8) & 0xFF); // MSB
	    pwmData[1] = (byte)(pwmPeriod & 0xFF);        // LSB
	    pwmData[2] = 0;
	    pwmData[3] = 0;

	    // Prepare duty cycle data
	    //byte[] dutyData = new byte[4];
	    //dutyData[2] = (byte)((targetDuty >> 8) & 0xFF);  // MSB
	    //dutyData[3] = (byte)(targetDuty & 0xFF);         // LSB
	    //dutyData[0] = 0;
	    //dutyData[1] = 0;
	    
	 // Prepare duty cycle data - corrected byte order
	    byte[] dutyData = new byte[4];
	    dutyData[0] = (byte)((targetDuty >> 8) & 0xFF);  // MSB
	    dutyData[1] = (byte)(targetDuty & 0xFF);         // LSB
	    dutyData[2] = 0;  // Preserve space for CLO data
	    dutyData[3] = 0;  // Preserve space for CLO data

	    // Write PWM period
	    writeSingleBlock((byte)0x0B, pwmData);
	    
	    // Write duty cycle
	    writeSingleBlock((byte)0x00, dutyData);

	    NLM0011Logger.debug(String.format("Writing Duty Cycle to block 0x00: MSB=0x%02X, LSB=0x%02X",
	        dutyData[2], dutyData[3]));
	}

		
	
	public Map<String, String> verifyBroadcastWrite(List<String> uids,
	        byte[] writtenPWM,
	        byte[] writtenDuty,
	        byte[] writtenMfgDate,
	        String writtenModel,
	        String writtenVersion) {
	    Map<String, String> results = new HashMap<>();

	    for (String uid : uids) {
	        try {
	            // Read blocks for PWM, duty, mfg date (existing checks)
	            byte[] readPWM = readSingleBlock(uid, (byte)0x0B);
	            byte[] readDuty = readSingleBlock(uid, (byte)0x00);
	            byte[] readMfg = readSingleBlock(uid, (byte)0x08);

	            if (isDefectivePattern(readPWM) || isDefectivePattern(readDuty) || isDefectivePattern(readMfg)) {
	                results.put(uid, "Failed");
	                continue;
	            }

	            // Read model blocks (04-06) using same approach as readSelectedDrivers
	            StringBuilder modelNumber = new StringBuilder();
	            for (byte block = 0x04; block <= 0x06; block++) {
	                byte[] currentBlock = readSingleBlock(uid, block);
	                for (int i = 3; i >= 0; i--) {
	                    if (currentBlock[i] != 0) {
	                        modelNumber.append((char)currentBlock[i]);
	                    }
	                }
	            }

	            // Read version block (07)
	            byte[] block07 = readSingleBlock(uid, (byte)0x07);
	            String version = String.format("%c%c%c",
	                (char)block07[3],  // Version letter
	                (char)block07[2],  // Decimal point
	                (char)block07[1]); // Version number

	            // Reorder writtenDuty bytes to match readDuty order
	            byte[] adjustedDuty = new byte[4];
	            adjustedDuty[2] = writtenDuty[0];  // MSB
	            adjustedDuty[3] = writtenDuty[1];  // LSB
	            adjustedDuty[0] = writtenDuty[2];
	            adjustedDuty[1] = writtenDuty[3];

	            // Compare all data including model and version
	            if (!Arrays.equals(readPWM, writtenPWM) ||
	                !Arrays.equals(readDuty, adjustedDuty) ||
	                !Arrays.equals(readMfg, writtenMfgDate) ||
	                !modelNumber.toString().equals(writtenModel) ||
	                !version.equals(writtenVersion)) {
	                results.put(uid, "Failed");
	                continue;
	            }

	            results.put(uid, "Success");

	        } catch (Exception e) {
	            results.put(uid, "Error");
	            NLM0011Logger.error("Verification failed for UID: " + uid, e);
	        }
	    }
	    return results;
	}

	
	private boolean isDefectivePattern(byte[] data) {
	    if (data == null || data.length == 0) return true;
	    
	    boolean allAA = true;
	    boolean all55 = true;
	    
	    for (byte b : data) {
	        if (b != (byte)0xAA) allAA = false;
	        if (b != (byte)0x55) all55 = false;
	    }
	    
	    return allAA || all55;
	}
	
	
	public boolean verifyConfiguration(String uid, DriverModel model, int current) {
	    try {
	        // Calculate expected values
	        int pwmPeriod = 27120000 / model.getPwmFrequency();
	        double maxDutyPercent = model.getMaxPwmDutyCycle() / 100.0;
	        double currentRatio = current / (double) model.getMaxCurrent();
	        int targetDuty = (int) (pwmPeriod * maxDutyPercent * currentRatio);

	        // Read back values
	        byte[] readBlock0B = readSingleBlock(uid, (byte)0x0B);
	        byte[] readBlock00 = readSingleBlock(uid, (byte)0x00);
	        String readModel = readModelNumber(uid);
	        String readVersion = readVersion(uid);

	        // Do actual comparisons
	        boolean pwmMatch = (readBlock0B[0] == (byte)((pwmPeriod >> 8) & 0xFF)) && 
	                          (readBlock0B[1] == (byte)(pwmPeriod & 0xFF));
	                          
	        boolean dutyMatch = (readBlock00[0] == (byte)((targetDuty >> 8) & 0xFF)) && 
	                           (readBlock00[1] == (byte)(targetDuty & 0xFF));
	                           
	        boolean modelMatch = readModel.equals(model.getModelNumber());
	        boolean versionMatch = readVersion.equals(model.getVersion());

	        // Log results
	        NLM0011Logger.debug(String.format(
	            "Verification for UID %s:\n" +
	            "PWM: %s\n" +
	            "Duty: %s\n" +
	            "Model: %s\n" +
	            "Version: %s", 
	            uid,
	            pwmMatch ? "PASS" : "FAIL",
	            dutyMatch ? "PASS" : "FAIL",
	            modelMatch ? "PASS" : "FAIL",
	            versionMatch ? "PASS" : "FAIL"));

	        return pwmMatch && dutyMatch && modelMatch && versionMatch;
	        
	    } catch (Exception e) {
	        NLM0011Logger.warning("Verification failed for UID " + uid + ": " + e.getMessage());
	        return false;
	    }
	}
	
	
	/*public boolean verifyConfiguration(String uid, DriverModel model, int current) {
	    try {
	        // Calculate expected values
	        int pwmPeriod = 27120000 / model.getPwmFrequency();
	        double maxDutyPercent = model.getMaxPwmDutyCycle() / 100.0;
	        double currentRatio = current / (double) model.getMaxCurrent();
	        int targetDuty = (int) (pwmPeriod * maxDutyPercent * currentRatio);

	        // Read back values
	        byte[] readBlock0B = readSingleBlock(uid, (byte)0x0B);
	        byte[] readBlock00 = readSingleBlock(uid, (byte)0x00);
	        byte[] readBlock04 = readSingleBlock(uid, (byte)0x04);
	        byte[] readBlock05 = readSingleBlock(uid, (byte)0x05);
	        byte[] readBlock06 = readSingleBlock(uid, (byte)0x06);
	        byte[] readBlock07 = readSingleBlock(uid, (byte)0x07);

	        // Check for defective tag pattern first (all 0x55 or 0xAA)
	        if (isDefectivePattern(readBlock04) || isDefectivePattern(readBlock05) || 
	            isDefectivePattern(readBlock06) || isDefectivePattern(readBlock07)) {
	            NLM0011Logger.warning("Defective tag pattern detected for UID: " + uid);
	            return false;
	        }

	        String readModel = readModelNumber(uid);
	        String readVersion = readVersion(uid);

	        // Do actual comparisons
	        boolean pwmMatch = (readBlock0B[0] == (byte)((pwmPeriod >> 8) & 0xFF)) &&
	                          (readBlock0B[1] == (byte)(pwmPeriod & 0xFF));

	        boolean dutyMatch = (readBlock00[0] == (byte)((targetDuty >> 8) & 0xFF)) &&
	                           (readBlock00[1] == (byte)(targetDuty & 0xFF));

	        boolean modelMatch = readModel.equals(model.getModelNumber());
	        boolean versionMatch = readVersion.equals(model.getVersion());

	        // Log results
	        NLM0011Logger.debug(String.format(
	            "Verification for UID %s:\n" +
	            "PWM: %s\n" +
	            "Duty: %s\n" +
	            "Model: %s\n" +
	            "Version: %s",
	            uid,
	            pwmMatch ? "PASS" : "FAIL",
	            dutyMatch ? "PASS" : "FAIL",
	            modelMatch ? "PASS" : "FAIL",
	            versionMatch ? "PASS" : "FAIL"));

	        return pwmMatch && dutyMatch && modelMatch && versionMatch;

	    } catch (Exception e) {
	        NLM0011Logger.warning("Verification failed for UID " + uid + ": " + e.getMessage());
	        return false;
	    }
	}*/
	
	//This method was the last method that didnt work so not 
	//reverting backn to above methoid, which itself was a modified version of the orignal
	/*public boolean verifyConfiguration(String uid, DriverModel model, int current) {
	    try {
	        // Read back all critical blocks
	        byte[] readBlock0B = readSingleBlock(uid, (byte)0x0B);  // PWM Period
	        byte[] readBlock00 = readSingleBlock(uid, (byte)0x00);  // Duty Cycle
	        byte[] readBlock04 = readSingleBlock(uid, (byte)0x04);  // Model part 1
	        byte[] readBlock05 = readSingleBlock(uid, (byte)0x05);  // Model part 2
	        byte[] readBlock06 = readSingleBlock(uid, (byte)0x06);  // Model part 3
	        byte[] readBlock07 = readSingleBlock(uid, (byte)0x07);  // Version
	        byte[] readBlock08 = readSingleBlock(uid, (byte)0x08);  // Manufacturing date

	        // Check if any blocks show defective pattern or failed to write
	        boolean isDefective = isDefectivePattern(readBlock0B) ||
	                            isDefectivePattern(readBlock00) ||
	                            isDefectivePattern(readBlock04) ||
	                            isDefectivePattern(readBlock05) ||
	                            isDefectivePattern(readBlock06) ||
	                            isDefectivePattern(readBlock07) ||
	                            isDefectivePattern(readBlock08);

	        if (isDefective) {
	            NLM0011Logger.warning("Tag " + uid + " shows defective block patterns - unable to store data");
	            return false;
	        }

	        // Calculate expected values
	        int pwmPeriod = 27120000 / model.getPwmFrequency();
	        double maxDutyPercent = model.getMaxPwmDutyCycle() / 100.0;
	        double currentRatio = current / (double) model.getMaxCurrent();
	        int targetDuty = (int) (pwmPeriod * maxDutyPercent * currentRatio);

	        // Verify each data point
	        boolean pwmMatch = (readBlock0B[0] == (byte)((pwmPeriod >> 8) & 0xFF)) &&
	                          (readBlock0B[1] == (byte)(pwmPeriod & 0xFF));
	        
	        boolean dutyMatch = (readBlock00[0] == (byte)((targetDuty >> 8) & 0xFF)) &&
	                           (readBlock00[1] == (byte)(targetDuty & 0xFF));

	        String readModel = readModelNumber(uid);
	        String readVersion = readVersion(uid);
	        
	        boolean modelMatch = readModel.equals(model.getModelNumber());
	        boolean versionMatch = readVersion.equals(model.getVersion());
	        
	        // Log detailed verification results
	        NLM0011Logger.debug(String.format(
	            "Verification details for UID %s:\n" +
	            "PWM Period: %s (Expected: %04X, Got: %02X%02X)\n" +
	            "Duty Cycle: %s (Expected: %04X, Got: %02X%02X)\n" +
	            "Model Number: %s (Expected: %s, Got: %s)\n" +
	            "Version: %s (Expected: %s, Got: %s)",
	            uid,
	            pwmMatch ? "PASS" : "FAIL", pwmPeriod, readBlock0B[0] & 0xFF, readBlock0B[1] & 0xFF,
	            dutyMatch ? "PASS" : "FAIL", targetDuty, readBlock00[0] & 0xFF, readBlock00[1] & 0xFF,
	            modelMatch ? "PASS" : "FAIL", model.getModelNumber(), readModel,
	            versionMatch ? "PASS" : "FAIL", model.getVersion(), readVersion));

	        boolean allDataValid = pwmMatch && dutyMatch && modelMatch && versionMatch;
	        
	        if (!allDataValid) {
	            NLM0011Logger.warning("Tag " + uid + " failed verification - data mismatch");
	        }

	        return allDataValid;

	    } catch (Exception e) {
	        NLM0011Logger.error("Verification failed for UID " + uid + ": " + e.getMessage());
	        return false;
	    }
	}*/
	
	
	/**
	 * Verifies that data read back matches what was written for all critical blocks.
	 * @param uid The tag UID
	 * @param writtenBlocks Map of block addresses to their written data
	 * @return true if all blocks read back match what was written, false otherwise
	 */
	/*public boolean verifyWrittenDataMatch(String uid, Map<Byte, byte[]> writtenBlocks) {
	    try {
	        // Check each block
	        for (Map.Entry<Byte, byte[]> entry : writtenBlocks.entrySet()) {
	            byte blockAddr = entry.getKey();
	            byte[] writtenData = entry.getValue();
	            
	            // Read back the block
	            byte[] readData = readSingleBlock(uid, blockAddr);
	            
	            // Compare written vs read data byte by byte
	            if (!Arrays.equals(writtenData, readData)) {
	                NLM0011Logger.warning("Data mismatch on UID " + uid + " block " + 
	                    String.format("0x%02X", blockAddr));
	                return false;
	            }
	        }
	        return true;
	    } catch (Exception e) {
	        NLM0011Logger.error("Error verifying written data for UID " + uid, e);
	        return false;
	    }
	}*/
	
	
	/**
	 * Verifies that data read back matches what was written
	 * @param uid The tag UID
	 * @param blockAddr Block address that was written
	 * @param writtenData Data that was written
	 * @return true if read data matches written data, false otherwise
	 */
	/*public boolean verifyWrittenDataMatch(String uid, byte blockAddr, byte[] writtenData) {
	    try {
	        byte[] readData = readSingleBlock(uid, blockAddr); 
	        return Arrays.equals(writtenData, readData);
	    } catch (Exception e) {
	        NLM0011Logger.error("Error verifying written data for UID " + uid + " block " + 
	            String.format("0x%02X", blockAddr), e);
	        return false;
	    }
	}*/
	
	
	/*public String verifyWrittenDataMatch(String uid, byte blockAddr, byte[] writtenData) {
	    try {
	        byte[] readData = readSingleBlock(uid, blockAddr);
	        
	        // Check for defective pattern
	        boolean isDefective = true;
	        for (byte b : readData) {
	            if (b != 0x55 && b != (byte)0xAA) {
	                isDefective = false;
	                break;
	            }
	        }
	        
	        if (isDefective) {
	            NLM0011Logger.debug("Defective tag pattern detected for UID " + uid);
	            return "Defective";
	        }
	        
	        // Check data match
	        if (Arrays.equals(writtenData, readData)) {
	            return "Success";
	        } else {
	            NLM0011Logger.debug("Data mismatch for UID " + uid + 
	                " Block " + String.format("0x%02X", blockAddr));
	            return "Failed";
	        }

	    } catch (Exception e) {
	        NLM0011Logger.error("Error verifying written data for UID " + uid + 
	            " block " + String.format("0x%02X", blockAddr), e);
	        return "Error";
	    }
	}*/
	
	
	
			
/**
 * Reads back and verifies written data
 * @return Map of block addresses to verification results
 */
public Map<Byte, Boolean> verifyWrittenData(String uid, 
    byte[] pwmData, byte[] dutyData, String modelNumber, String version) 
    throws Exception {
    
    Map<Byte, Boolean> results = new HashMap<>();
    
    // Verify PWM and Duty Cycle
    byte[] readPwm = readSingleBlock(uid, (byte)0x0B);
    byte[] readDuty = readSingleBlock(uid, (byte)0x00);
    results.put((byte)0x0B, Arrays.equals(readPwm, pwmData));
    results.put((byte)0x00, Arrays.equals(readDuty, dutyData));
    
    // Verify Model Number and Version
    String readModel = readModelNumber(uid);
    String readVersion = readVersion(uid);
    results.put((byte)0x04, modelNumber.equals(readModel));
    results.put((byte)0x07, version.equals(readVersion));
    
    return results;
}

    

      private byte[] intToByteArray(int value) {
        return new byte[] {
            (byte)(value >>> 24),
            (byte)(value >>> 16),
            (byte)(value >>> 8),
            (byte)value};
    }

    public void configurePWM(int frequency) throws Exception {
        int tPWM = (int) Math.round(27120000.0 / frequency);
        writeSingleBlock((byte)0x0B, intToByteArray(tPWM));
    }

    public void configureMaxDutyCycle(int dutyCycle) throws Exception {
        int tPWM = readSingleBlockAsInt((byte)0x0B);
        int dutyValue = (int) Math.round(tPWM * (dutyCycle / 100.0));
        writeSingleBlock((byte)0x00, intToByteArray(dutyValue));
    }

    public void configureOutputCurrent(int currentMa, DriverModel model) throws Exception {
        int maxDutyCycle = readSingleBlockAsInt((byte)0x00);
        int dutyValue = (int) Math.round(maxDutyCycle * ((double)currentMa / model.getMaxCurrent()));
        writeSingleBlock((byte)0x00, intToByteArray(dutyValue));
    }

    private int readSingleBlockAsInt(byte address) throws Exception {
        byte[] data = readSingleBlock(UIDStr, address);  // Updated line
        return (data[0] & 0xFF) << 24 | (data[1] & 0xFF) << 16 | (data[2] & 0xFF) << 8 | (data[3] & 0xFF);
    }

    public List<String> getDetectedUIDs() {
        return new ArrayList<>(detectedUIDs);
    }

   
}