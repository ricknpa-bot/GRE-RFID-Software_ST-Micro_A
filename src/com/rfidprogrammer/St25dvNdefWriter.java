package com.rfidprogrammer;

import java.io.ByteArrayOutputStream;
import java.io.UnsupportedEncodingException;

/**
 * Builds the NDEF TLV byte stream for ST25DV02K-W1 user memory (AREA1).
 *
 * Record order must exactly match NdefType5Parser's positional field mapping:
 *   record[0] = model number      (up to 20 chars)
 *   record[1] = version           (up to 5 chars, format "XX.XX")
 *   record[2] = manufacturing date (format "YYYY/MM/DD")
 *   record[3] = factory ID        (exactly 2 chars)
 *   record[4] = min current mA    (as decimal string, e.g. "300")
 *   record[5] = max current mA    (as decimal string, e.g. "1400")
 *
 * This encoding is the mirror image of NdefType5Parser.decodeTextRecordPayload().
 * The CDI mobile app (device_info.dart) is the authoritative spec for the field
 * order and format — keep this in sync with that file and NdefType5Parser.java.
 */
public class St25dvNdefWriter {

    private St25dvNdefWriter() {}

    /**
     * Builds the NDEF TLV byte stream to write to AREA1 starting at block 0x01.
     * The returned array is padded to a multiple of 4 bytes (one ST25DV block = 4 bytes).
     * Caller writes result[0..3] to block 0x01, result[4..7] to block 0x02, etc.
     */
    public static byte[] buildNdefTlv(String model, String version, String mfgDate,
            String factoryId, int minCurrentMa, int maxCurrentMa) {

        String[] values = {
            model,
            version,
            mfgDate,
            factoryId,
            String.valueOf(minCurrentMa),
            String.valueOf(maxCurrentMa)
        };

        ByteArrayOutputStream ndefMessage = new ByteArrayOutputStream();
        for (int i = 0; i < values.length; i++) {
            byte[] record = buildTextRecord(values[i], i == 0, i == values.length - 1);
            ndefMessage.write(record, 0, record.length);
        }

        byte[] messageBytes = ndefMessage.toByteArray();

        // TLV: type 0x03 (NDEF Message), length (1 or 3 bytes), payload, terminator 0xFE
        ByteArrayOutputStream tlv = new ByteArrayOutputStream();
        tlv.write(0x03);
        int msgLen = messageBytes.length;
        if (msgLen < 0xFF) {
            tlv.write(msgLen);
        } else {
            tlv.write(0xFF);
            tlv.write((msgLen >> 8) & 0xFF);
            tlv.write(msgLen & 0xFF);
        }
        tlv.write(messageBytes, 0, messageBytes.length);
        tlv.write(0xFE); // Terminator TLV

        byte[] raw = tlv.toByteArray();
        int padded = ((raw.length + 3) / 4) * 4;
        byte[] result = new byte[padded];
        System.arraycopy(raw, 0, result, 0, raw.length);
        return result;
    }

    /**
     * One NFC Forum Well-Known Text record (TNF=0x01, SR, type='T').
     * Header flags: MB (bit7) set on first record, ME (bit6) set on last record.
     * Payload: [status=0x02][0x65='e'][0x6E='n'][UTF-8 text bytes]
     */
    private static byte[] buildTextRecord(String text, boolean isMessageBegin, boolean isMessageEnd) {
        byte[] textBytes;
        try {
            textBytes = text.getBytes("UTF-8");
        } catch (UnsupportedEncodingException e) {
            textBytes = text.getBytes();
        }

        byte[] payload = new byte[3 + textBytes.length];
        payload[0] = 0x02; // UTF-8 encoding, language code length = 2
        payload[1] = 0x65; // 'e'
        payload[2] = 0x6E; // 'n'
        System.arraycopy(textBytes, 0, payload, 3, textBytes.length);

        int header = 0x10 | 0x01; // SR=1, TNF=Well-Known (0x01)
        if (isMessageBegin) header |= 0x80; // MB
        if (isMessageEnd)   header |= 0x40; // ME

        ByteArrayOutputStream record = new ByteArrayOutputStream();
        record.write(header);
        record.write(0x01);           // Type length = 1
        record.write(payload.length); // Payload length (uint8 for SR; payload always < 256)
        record.write(0x54);           // Type byte = 'T'
        record.write(payload, 0, payload.length);
        return record.toByteArray();
    }
}
