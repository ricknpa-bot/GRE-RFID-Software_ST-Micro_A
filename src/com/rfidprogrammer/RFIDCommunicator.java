package com.rfidprogrammer;

import java.util.ArrayList;
import java.util.List;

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
    private static final String ST25DV_UID_PREFIX = "E002"; // ST Micro ST25DV
    private String UIDStr = "0000000000000000";
    private String UIDStrRev = "0000000000000000";
    private List<String> detectedUIDs = new ArrayList<>();
    private DriverModelManager driverModelManager;
    private byte ISO_15693_Mode = 0x09;
    private boolean useDataModulation = true;

    // ST25DV02K-W1 memory map
    private static final byte ST25DV_AREA1_START_BLOCK = 0x01;
    private static final int  ST25DV_AREA1_BLOCK_COUNT = 31; // blocks 0x01..0x1F = 124 bytes
    public  static final byte ST25DV_PWM1_CTRL_BLOCK   = (byte) 0xF8;

    // Factory defaults — fresh chips from component supplier (ST datasheet Table 26)
    private static final int   ST25DV_PWM_PASSWORD_NUMBER = 0x00;
    public  static final byte[] ST25DV_DEFAULT_PASSWORD   = new byte[]{0x00, 0x00, 0x00, 0x00};

    // NFC Forum Type 5 / ISO15693 CC block value for ST25DV02K-W1 (256-byte user area).
    // CC[1]=0x40: Version 1.0, always-read (NBr=00), always-write (NBw=00).
    // CC[2]=0x1F: MLEN = (256/8) - 1 = 31; CC[3]=0x00.
    private static final byte[] ST25DV_CC_BYTES = new byte[]{(byte)0xE2, 0x40, 0x1F, 0x00};

    // PWM period for 1 kHz from a 16 MHz clock; factory-set on every tag.
    static final int FACTORY_PWM_PERIOD = 16000;


    public void setDataModulation(boolean enabled) {
        useDataModulation = enabled;
        if (enabled) {
            ISO_15693_Mode = (byte)(ISO_15693_Mode | 0x02);
        } else {
            ISO_15693_Mode = (byte)(ISO_15693_Mode & ~0x02);
        }
        System.out.println("Data modulation set to: " + (enabled ? "10%" : "100%"));
        NLM0011Logger.debug("ISO_15693_Mode set to: 0x" + String.format("%02X", ISO_15693_Mode));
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
            reader.IHmTable.setSize(128);
            reader.ILog.addProtocolEventListener(this, ILogGroup.EventID.TRANSCEIVE_AS_STRING);
            UIDStr = "0000000000000000";
            UIDStrRev = new StringBuilder(UIDStr).reverse().toString();
        } catch (Exception e) {
            throw new RuntimeException("Error initializing RFID reader: " + e.getMessage(), e);
        }
    }

    public RFIDCommunicator() {
        try {
            reader = new ReaderModule();
            reader.IHmTable.setSize(128);
            reader.ILog.addProtocolEventListener(this, ILogGroup.EventID.TRANSCEIVE_AS_STRING);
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

    public boolean isReaderConnected() {
        return reader != null && reader.IPort.isConnected();
    }

    public String performInventory() throws Exception {
        performRFReset();
        System.out.println("Performing inventory...");
        reader.IHmTable.reset();
        reader.ICmd.setCommandPara(ReaderCommand._0xB0.SUB_COMMAND, (byte) 0x01);
        reader.ICmd.setCommandPara(ReaderCommand._0xB0.SubCmd._0x01.Req.MODE, (byte) 0x00);

        int back = reader.ICmd.sendProtocol((byte) 0xB0);

        if (back == 0x00) {
            StringBuilder result = new StringBuilder();
            detectedUIDs.clear();
            UIDStr = "0000000000000000";
            UIDStrRev = "0000000000000000";
            boolean validTagsFound = false;

            for (int idx = 0; idx < reader.IHmTable.getLength(); idx++) {
                IHmTableGroup.HmTableItem item = reader.IHmTable.getItemByIndex(idx);
                if (item != null) {
                    String uid = item.getIDD();
                    System.out.println("DEBUG: Detected UID = " + uid);
                    if (uid.length() >= 4 && uid.substring(0, 4).equals(ST25DV_UID_PREFIX)) {
                        result.append("UID: ").append(uid).append("\n");
                        detectedUIDs.add(uid);
                        validTagsFound = true;
                        if (UIDStr.equals("0000000000000000")) {
                            updateUID(uid, false);
                        }
                    } else {
                        result.append("Unsupported TAG; UID: ").append(uid).append("\n");
                    }
                }
            }

            if (reader.IHmTable.getLength() == 0) {
                return "No Drivers Detected - Make sure to place drivers on RFID reader surface";
            } else if (!validTagsFound) {
                return "Invalid Drivers Detected - Make sure to place only ST25DV drivers on RFID reader surface";
            }
            return result.toString().trim();

        } else if (back == 0x01 || back == 0x95) {
            return "No Drivers Detected - Make sure to place drivers on RFID reader surface";
        } else if (back == 0x02) {
            return "Invalid Drivers Detected - Make sure to place only ST25DV drivers on RFID reader surface";
        } else {
            throw new Exception(reader.getReaderImpl().getErrorText(back));
        }
    }

    // -------------------------------------------------------------------------
    // Read infrastructure
    // -------------------------------------------------------------------------

    public byte[] readSingleBlock(String uid, byte address) throws Exception {
        if (uid == null || uid.isEmpty() || uid.equals("0000000000000000")) {
            throw new NLM0011ErrorCode(0, "Unsupported TAG or unknown UID; Please issue Inventory command first!");
        }
        try {
            FedmIscReader iscReader = reader.getReaderImpl();
            FeIscProtocol localFeIscProtocol = new FeIscProtocol();
            String uidRev = reverseUID(uid);
            String cmd = "02"
                + "0017"
                + "FF"
                + "BF"
                + "01"
                + "0038"
                + "0000"
                + "22"
                + "20"
                + uidRev
                + String.format("%02X", address);

            String response = iscReader.sendTransparent(cmd, true);
            if (response == null || response.isEmpty()) {
                throw new FedmException("No response from reader", Fedm.ERROR_NO_DATA);
            }
            localFeIscProtocol.recProtocol = FeHexConvert.hexStringToByteArray(response);
            int result = iscReader.splitRecProtocol(localFeIscProtocol);

            if (result == 0x95) {
                throw new NLM0011ErrorCode(localFeIscProtocol.recData[0]);
            }
            if (result == 0) {
                return processReadResponse(localFeIscProtocol);
            }
            throw new FedmException(iscReader.getErrorText(Fedm.ERROR_NO_DATA), Fedm.ERROR_NO_DATA);
        } catch (Exception e) {
            System.err.println("Error during read operation: " + e.getMessage());
            throw e;
        }
    }

    // Returns bytes in reversed (MSB-first) order — readSingleBlock/processReadResponse
    // convention; callers needing natural byte order must call toNaturalBlockOrder().
    private byte[] processReadResponse(FeIscProtocol protocol) {
        byte[] data = new byte[4];
        for (int j = 4; j >= 1; j--) {
            data[4 - j] = (byte) protocol.recData[j];
        }
        System.out.printf("Raw read data (bytes 3,2,1,0): 0x%02X %02X %02X %02X\n",
            data[3], data[2], data[1], data[0]);
        return data;
    }

    // readSingleBlock() reverses bytes (NLM0011 legacy). This undoes that so
    // result[0] = lowest-address byte, matching ST25DV little-endian encoding.
    private byte[] toNaturalBlockOrder(byte[] reversedData) {
        return new byte[]{ reversedData[3], reversedData[2], reversedData[1], reversedData[0] };
    }

    /** Reads any ST25DV block and returns bytes in natural (physical address) order. */
    public byte[] readBlockNatural(String uid, byte blockAddress) throws Exception {
        return toNaturalBlockOrder(readSingleBlock(uid, blockAddress));
    }

    /** Reads AREA1 (blocks 0x01-0x1F, 124 bytes) concatenated in natural address order. */
    public byte[] readArea1Raw(String uid) throws Exception {
        byte[] result = new byte[ST25DV_AREA1_BLOCK_COUNT * 4];
        for (int i = 0; i < ST25DV_AREA1_BLOCK_COUNT; i++) {
            byte blockAddress = (byte)(ST25DV_AREA1_START_BLOCK + i);
            byte[] block = toNaturalBlockOrder(readSingleBlock(uid, blockAddress));
            System.arraycopy(block, 0, result, i * 4, 4);
        }
        System.out.println("DEBUG ST25DV AREA1 raw: 0x" + bytesToHex(result));
        return result;
    }

    /** Reads and parses the 6 device-info NDEF fields from AREA1. */
    public St25dvDeviceInfo readDeviceInfo(String uid) throws Exception {
        byte[] area1Raw = readArea1Raw(uid);
        St25dvDeviceInfo info = NdefType5Parser.parseDeviceInfo(area1Raw);
        System.out.println("DEBUG ST25DV DeviceInfo: " + info);
        return info;
    }

    /** Reads and decodes PWM_CTRL block 0xF8 (or 0xF9 for channel B). */
    public St25dvPwmChannel readPwmChannel(String uid, byte blockAddress) throws Exception {
        byte[] block = readBlockNatural(uid, blockAddress);
        System.out.println(String.format("DEBUG ST25DV PWM_CTRL 0x%02X raw: 0x%s",
            blockAddress, bytesToHex(block)));
        return St25dvPwmChannel.fromBlockBytes(block);
    }

    // -------------------------------------------------------------------------
    // Write infrastructure
    // -------------------------------------------------------------------------

    /**
     * Addressed write to one ST25DV block in natural byte order.
     * Uses flags=0x22 (addressed, high data-rate, single sub-carrier) — same as
     * reads. A hardware test confirmed that non-addressed writes (flags from the
     * NLM0011 path) are acknowledged but never actually change the stored data.
     */
    public void writeBlockNatural(String uid, byte blockAddress, byte[] naturalOrderBytes) throws Exception {
        if (naturalOrderBytes == null || naturalOrderBytes.length != 4) {
            throw new IllegalArgumentException("Data block must be exactly 4 bytes.");
        }
        String uidRev = reverseUID(uid);
        String hexData = bytesToHexString(naturalOrderBytes);
        String cmd = "02"
            + "001B"
            + "FF"
            + "BF"
            + "02"
            + "0018"
            + "0000"
            + "22"
            + "21"
            + uidRev
            + String.format("%02X", blockAddress)
            + hexData;

        NLM0011Logger.debug("ST25DV write command (addressed, flags=22): 0x" + cmd);

        FedmIscReader iscReader = reader.getReaderImpl();
        String response = iscReader.sendTransparent(cmd, true);
        if (response == null || response.isEmpty()) {
            throw new FedmException("No response from reader", Fedm.ERROR_NO_DATA);
        }

        FeIscProtocol protocol = new FeIscProtocol();
        protocol.recProtocol = FeHexConvert.hexStringToByteArray(response);
        int result = iscReader.splitRecProtocol(protocol);
        NLM0011Logger.debug(String.format("ST25DV write response: raw=0x%s result=0x%02X", response, result));

        if (result == 0x95) {
            throw new NLM0011ErrorCode(protocol.recData[0]);
        }
        if (result == 0x84 || result == 0x01) {
            // RF-Warning or No-Transponder: EEPROM may have programmed but tag's ack was lost.
            NLM0011Logger.debug(String.format(
                "writeBlockNatural: reader status 0x%02X on block 0x%02X — verify via read-back", result, blockAddress));
            return;
        }
        if (result != 0) {
            throw new FedmException(iscReader.getErrorText(Fedm.ERROR_NO_DATA), Fedm.ERROR_NO_DATA);
        }
        NLM0011Logger.debug(String.format("ST25DV write successful block 0x%02X", blockAddress));
    }

    // -------------------------------------------------------------------------
    // ST25DV password and system register
    // -------------------------------------------------------------------------

    /**
     * Reads one ST25DV system configuration register (Read Configuration, ISO 15693
     * command A0h). E.g. APSA register (0x02) reports whether PWM_CTRL requires a
     * password. Not a user-memory block — uses a different command than readSingleBlock.
     */
    public int readSystemRegister(String uid, int registerAddress) throws Exception {
        String uidRev = reverseUID(uid);
        String cmd = "02"
            + "0018"
            + "FF"
            + "BF"
            + "01"
            + "0020"
            + "0000"
            + "22"
            + "A0"
            + "02"
            + uidRev
            + String.format("%02X", registerAddress);

        FedmIscReader iscReader = reader.getReaderImpl();
        String response = iscReader.sendTransparent(cmd, true);
        if (response == null || response.isEmpty()) {
            throw new FedmException("No response from reader", Fedm.ERROR_NO_DATA);
        }
        FeIscProtocol protocol = new FeIscProtocol();
        protocol.recProtocol = FeHexConvert.hexStringToByteArray(response);
        int result = iscReader.splitRecProtocol(protocol);
        if (result == 0x95) throw new NLM0011ErrorCode(protocol.recData[0]);
        if (result != 0) throw new FedmException(iscReader.getErrorText(Fedm.ERROR_NO_DATA), Fedm.ERROR_NO_DATA);
        int value = protocol.recData[1] & 0xFF;
        System.out.println(String.format("DEBUG ST25DV Read Configuration reg 0x%02X = 0x%02X", registerAddress, value));
        return value;
    }

    /**
     * Presents a password (ISO 15693 command B3h) to open a security session for
     * one area. Area/password numbers: 0x00=PWM_CTRL, 0x01=AREA1, 0x02=AREA2, 0x03=Config.
     * The session opened does not persist across unrelated commands — present
     * immediately before each protected write.
     */
    public void presentPassword(String uid, int passwordNumber, byte[] password) throws Exception {
        if (password == null || password.length != 4) {
            throw new IllegalArgumentException("Password must be exactly 4 bytes.");
        }
        String uidRev = reverseUID(uid);
        String cmd = "02"
            + "001C"
            + "FF"
            + "BF"
            + "02"
            + "0018"
            + "0000"
            + "22"
            + "B3"
            + "02"
            + uidRev
            + String.format("%02X", passwordNumber)
            + bytesToHexString(password);

        NLM0011Logger.debug("ST25DV Present Password command: 0x" + cmd);

        FedmIscReader iscReader = reader.getReaderImpl();
        String response = iscReader.sendTransparent(cmd, true);
        if (response == null || response.isEmpty()) {
            throw new FedmException("No response from reader", Fedm.ERROR_NO_DATA);
        }
        FeIscProtocol protocol = new FeIscProtocol();
        protocol.recProtocol = FeHexConvert.hexStringToByteArray(response);
        int result = iscReader.splitRecProtocol(protocol);

        if (result == 0x95) {
            int errorCode = protocol.recData[0] & 0xFF;
            throw new NLM0011ErrorCode(errorCode);
        }
        if (result != 0) {
            throw new FedmException(iscReader.getErrorText(Fedm.ERROR_NO_DATA), Fedm.ERROR_NO_DATA);
        }
        NLM0011Logger.debug(String.format("Presented password for area 0x%02X: success", passwordNumber));
    }

    /** Presents the PWM password; silently ignores error 0x01 (protection not provisioned). */
    private void tryPresentPwmPassword(String uid, byte[] password) {
        try {
            presentPassword(uid, ST25DV_PWM_PASSWORD_NUMBER, password);
        } catch (NLM0011ErrorCode e) {
            if ((e.getErrorCode() & 0xFF) != 0x01) {
                NLM0011Logger.debug("PWM password presentation returned non-trivial error: " + e.getMessage());
            }
        } catch (Exception e) {
            NLM0011Logger.debug("PWM password presentation failed (ignored): " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Factory initialization
    // -------------------------------------------------------------------------

    /**
     * Fully initializes one ST25DV02K-W1 tag for a GRE driver:
     *   1. Writes CC (block 0x00)
     *   2. Writes NDEF TLV with all 6 device-info records (AREA1, blocks 0x01-0x1F)
     *   3. Writes PWM1_CTRL (block 0xF8): enabled, period=16000, pulseWidth for targetCurrentMa
     */
    public void initializeTag(String uid, String model, String version, String mfgDate,
            String factoryId, int minCurrentMa, int maxCurrentMa, int targetCurrentMa)
            throws Exception {
        // Step 1: Write Capability Container
        writeBlockNatural(uid, (byte)0x00, ST25DV_CC_BYTES);

        // Step 2: Write NDEF TLV to AREA1
        byte[] ndefTlv = St25dvNdefWriter.buildNdefTlv(model, version, mfgDate, factoryId,
            minCurrentMa, maxCurrentMa);
        int blockCount = ndefTlv.length / 4;
        if (blockCount > ST25DV_AREA1_BLOCK_COUNT) {
            throw new Exception(String.format(
                "NDEF TLV too large for AREA1 (%d bytes, max %d)", ndefTlv.length, ST25DV_AREA1_BLOCK_COUNT * 4));
        }
        for (int i = 0; i < blockCount; i++) {
            byte[] blockData = new byte[4];
            System.arraycopy(ndefTlv, i * 4, blockData, 0, 4);
            writeBlockNatural(uid, (byte)(ST25DV_AREA1_START_BLOCK + i), blockData);
        }

        // Step 3: Write PWM1_CTRL — present password first in case protection is active
        tryPresentPwmPassword(uid, ST25DV_DEFAULT_PASSWORD);
        St25dvPwmChannel initialChannel = new St25dvPwmChannel(true, 0, FACTORY_PWM_PERIOD)
            .withTargetCurrentMa(targetCurrentMa, minCurrentMa, maxCurrentMa);
        System.out.println(String.format(
            "DEBUG initializeTag: uid=%s period=%d pulseWidth=%d (target %dmA range %d-%dmA)",
            uid, initialChannel.getPeriod(), initialChannel.getPulseWidth(),
            targetCurrentMa, minCurrentMa, maxCurrentMa));
        writeBlockNatural(uid, ST25DV_PWM1_CTRL_BLOCK, initialChannel.toBlockBytes());
    }

    /**
     * Reads back a tag after initializeTag() and checks all six NDEF fields plus the
     * PWM_CTRL register. Returns "Success" or a short failure description.
     */
    public String verifyTagInitialization(String uid, String expectedModel, String expectedVersion,
            String expectedMfgDate, String expectedFactoryId, int expectedMinCurrentMa,
            int expectedMaxCurrentMa, int targetCurrentMa) {
        try {
            St25dvDeviceInfo info = readDeviceInfo(uid);
            if (!expectedModel.trim().equals(info.getModelNumber().trim()))
                return "Failed (model: expected '" + expectedModel + "' got '" + info.getModelNumber() + "')";
            if (!expectedVersion.trim().equals(info.getVersionNumber().trim()))
                return "Failed (version: expected '" + expectedVersion + "' got '" + info.getVersionNumber() + "')";
            if (!expectedMfgDate.trim().equals(info.getMfgDate().trim()))
                return "Failed (mfgDate: expected '" + expectedMfgDate + "' got '" + info.getMfgDate() + "')";
            if (!expectedFactoryId.trim().equals(info.getFactoryId().trim()))
                return "Failed (factoryId: expected '" + expectedFactoryId + "' got '" + info.getFactoryId() + "')";
            if (!Integer.valueOf(expectedMinCurrentMa).equals(info.getMinCurrentMa()))
                return "Failed (minCurrent: expected " + expectedMinCurrentMa + " got " + info.getMinCurrentMa() + ")";
            if (!Integer.valueOf(expectedMaxCurrentMa).equals(info.getMaxCurrentMa()))
                return "Failed (maxCurrent: expected " + expectedMaxCurrentMa + " got " + info.getMaxCurrentMa() + ")";

            St25dvPwmChannel pwm = readPwmChannel(uid, ST25DV_PWM1_CTRL_BLOCK);
            if (!pwm.isEnabled())
                return "Failed (PWM not enabled)";
            if (pwm.getPeriod() != FACTORY_PWM_PERIOD)
                return "Failed (period: expected " + FACTORY_PWM_PERIOD + " got " + pwm.getPeriod() + ")";

            return "Success";
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    // -------------------------------------------------------------------------
    // Utility
    // -------------------------------------------------------------------------

    public List<String> getDetectedUIDs() {
        return new ArrayList<>(detectedUIDs);
    }

    private synchronized void updateUID(String uid, boolean clearIfEmpty) {
        if (uid == null || (clearIfEmpty && uid.isEmpty())) {
            UIDStr = "0000000000000000";
            UIDStrRev = "0000000000000000";
            return;
        }
        if (uid.length() >= 4 && uid.substring(0, 4).equals(ST25DV_UID_PREFIX)) {
            UIDStr = uid;
            UIDStrRev = reverseUID(uid);
            if (!detectedUIDs.contains(uid)) {
                detectedUIDs.add(uid);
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

    private String bytesToHexString(byte[] bytes) {
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02X", b));
        }
        return hex.toString();
    }

    private void configureReaderCFG4(boolean forceReconfigure) throws Exception {
        if (!forceReconfigure && reader.IPort.isConnected()) {
            return;
        }
        int mode = 0x09;
        if (useDataModulation) {
            mode += 0x02;
        }
        String cfg4Str = reader.getReaderImpl().sendProtocol((byte) 0x80, "04");
        String newCfg4Str = "04" + cfg4Str.substring(0, 8)
            + FeHexConvert.byteToHexString((byte) mode)
            + cfg4Str.substring(10);
        reader.getReaderImpl().sendProtocol((byte) 0x81, newCfg4Str);
        cfg4Str = reader.getReaderImpl().sendProtocol((byte) 0x80, "04");
        System.out.println("CFG4 Configuration: " + cfg4Str);
    }
}
