package com.rfidprogrammer;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses the NFC Forum Type 5 Tag TLV structure and NDEF Text records stored
 * in AREA1 of the ST25DV02K-W1 chip, and maps them onto the six device-info
 * fields written by the factory programming tool: Model, Version, Mfg Date,
 * Factory ID, Min Current, Max Current (in that fixed order).
 *
 * This is a Java port of the CDI mobile app's NdefType5Parser + DeviceInfoMapper
 * (lib/core/nfc/parsers/ndef_type5_parser.dart and
 * lib/core/mappers/device_info_mapper.dart), kept in lockstep so the PC tool
 * and mobile app interpret tags identically.
 */
public class NdefType5Parser {

    // TLV type codes
    private static final int TLV_NULL = 0x00;
    private static final int TLV_NDEF_MESSAGE = 0x03;
    private static final int TLV_PROPRIETARY = 0xFD;
    private static final int TLV_TERMINATOR = 0xFE;

    // NDEF record header flags
    private static final int FLAG_SR = 0x10; // Short Record
    private static final int FLAG_IL = 0x08; // ID Length present
    private static final int FLAG_ME = 0x40; // Message End
    private static final int TNF_MASK = 0x07;
    private static final int TNF_WELL_KNOWN = 0x01;

    private NdefType5Parser() { }

    /** Decoded NDEF record: just enough to identify Text records and extract their payload. */
    private static class NdefRecord {
        final int tnf;
        final byte[] type;
        final byte[] payload;
        final boolean isMessageEnd;

        NdefRecord(int tnf, byte[] type, byte[] payload, boolean isMessageEnd) {
            this.tnf = tnf;
            this.type = type;
            this.payload = payload;
            this.isMessageEnd = isMessageEnd;
        }

        boolean isWellKnownText() {
            return tnf == TNF_WELL_KNOWN && type.length > 0 && type[0] == 'T';
        }
    }

    /**
     * Parses AREA1's raw bytes (blocks 0x01.. concatenated) into a St25dvDeviceInfo.
     * Returns St25dvDeviceInfo.empty() if no NDEF Message TLV / text records are found.
     */
    public static St25dvDeviceInfo parseDeviceInfo(byte[] area1RawBytes) {
        byte[] ndefMessageBytes = extractNdefMessageBytes(area1RawBytes);
        if (ndefMessageBytes == null || ndefMessageBytes.length == 0) {
            return St25dvDeviceInfo.empty();
        }

        List<NdefRecord> records = parseNdefRecords(ndefMessageBytes);
        List<String> textValues = new ArrayList<>();
        for (NdefRecord record : records) {
            if (record.isWellKnownText()) {
                String text = decodeTextRecordPayload(record.payload);
                if (text != null) {
                    textValues.add(text);
                }
            }
        }

        if (textValues.isEmpty()) {
            return St25dvDeviceInfo.empty();
        }

        String model = textValues.size() > 0 ? textValues.get(0) : "";
        String version = textValues.size() > 1 ? textValues.get(1) : "";
        String mfgDate = textValues.size() > 2 ? textValues.get(2) : "";
        String factoryId = textValues.size() > 3 ? textValues.get(3) : "";
        Integer minCurrentMa = textValues.size() > 4 ? tryParseInt(textValues.get(4)) : null;
        Integer maxCurrentMa = textValues.size() > 5 ? tryParseInt(textValues.get(5)) : null;

        return new St25dvDeviceInfo(model, version, mfgDate, factoryId, minCurrentMa, maxCurrentMa);
    }

    private static Integer tryParseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Walks the TLV stream and returns the value bytes of the first NDEF Message TLV (type 0x03). */
    private static byte[] extractNdefMessageBytes(byte[] data) {
        if (data == null || data.length == 0) {
            return null;
        }

        int offset = 0;
        while (offset < data.length) {
            int type = data[offset] & 0xFF;
            offset++;

            if (type == TLV_NULL) {
                continue; // NULL TLV has no length field
            }
            if (type == TLV_TERMINATOR) {
                break;
            }
            if (offset >= data.length) {
                break;
            }

            int length;
            if ((data[offset] & 0xFF) == 0xFF) {
                // 3-byte length format: 0xFF followed by 2-byte big-endian length
                if (offset + 2 >= data.length) break;
                length = ((data[offset + 1] & 0xFF) << 8) | (data[offset + 2] & 0xFF);
                offset += 3;
            } else {
                length = data[offset] & 0xFF;
                offset++;
            }

            if (offset + length > data.length) {
                break;
            }

            if (type == TLV_NDEF_MESSAGE) {
                byte[] result = new byte[length];
                System.arraycopy(data, offset, result, 0, length);
                return result;
            }

            // Proprietary or unknown TLV - skip its value and keep scanning
            offset += length;
        }
        return null;
    }

    private static List<NdefRecord> parseNdefRecords(byte[] ndefBytes) {
        List<NdefRecord> records = new ArrayList<>();
        int offset = 0;

        while (offset < ndefBytes.length) {
            ParsedRecord parsed = parseSingleRecord(ndefBytes, offset);
            if (parsed == null) {
                break;
            }
            records.add(parsed.record);
            offset = parsed.nextOffset;
            if (parsed.record.isMessageEnd) {
                break;
            }
        }
        return records;
    }

    private static class ParsedRecord {
        final NdefRecord record;
        final int nextOffset;

        ParsedRecord(NdefRecord record, int nextOffset) {
            this.record = record;
            this.nextOffset = nextOffset;
        }
    }

    private static ParsedRecord parseSingleRecord(byte[] data, int offset) {
        if (offset >= data.length) return null;

        int header = data[offset] & 0xFF;
        offset++;

        int tnf = header & TNF_MASK;
        boolean isShortRecord = (header & FLAG_SR) != 0;
        boolean hasIdLength = (header & FLAG_IL) != 0;
        boolean isMessageEnd = (header & FLAG_ME) != 0;

        if (offset >= data.length) return null;
        int typeLength = data[offset] & 0xFF;
        offset++;

        int payloadLength;
        if (isShortRecord) {
            if (offset >= data.length) return null;
            payloadLength = data[offset] & 0xFF;
            offset++;
        } else {
            if (offset + 3 >= data.length) return null;
            payloadLength = ((data[offset] & 0xFF) << 24)
                | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8)
                | (data[offset + 3] & 0xFF);
            offset += 4;
        }

        int idLength = 0;
        if (hasIdLength) {
            if (offset >= data.length) return null;
            idLength = data[offset] & 0xFF;
            offset++;
        }

        if (offset + typeLength > data.length) return null;
        byte[] type = new byte[typeLength];
        System.arraycopy(data, offset, type, 0, typeLength);
        offset += typeLength;

        if (idLength > 0) {
            if (offset + idLength > data.length) return null;
            offset += idLength;
        }

        if (offset + payloadLength > data.length) return null;
        byte[] payload = new byte[payloadLength];
        System.arraycopy(data, offset, payload, 0, payloadLength);
        offset += payloadLength;

        NdefRecord record = new NdefRecord(tnf, type, payload, isMessageEnd);
        return new ParsedRecord(record, offset);
    }

    /** Decodes a well-known Text record payload: [status byte][language code][UTF-8 text]. */
    private static String decodeTextRecordPayload(byte[] payload) {
        if (payload == null || payload.length == 0) return null;
        try {
            int statusByte = payload[0] & 0xFF;
            int languageCodeLength = statusByte & 0x3F; // lower 6 bits
            int textStart = 1 + languageCodeLength;
            if (textStart > payload.length) return null;
            int textLength = payload.length - textStart;
            return new String(payload, textStart, textLength, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return null;
        }
    }
}
