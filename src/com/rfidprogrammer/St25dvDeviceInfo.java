package com.rfidprogrammer;

/**
 * Manufacturing/model data stored as NDEF text records in AREA1 of the
 * ST25DV02K-W1 chip. Mirrors the CDI mobile app's DeviceInfo model so both
 * tools agree on field order and meaning.
 */
public class St25dvDeviceInfo {
    private final String modelNumber;
    private final String versionNumber;
    private final String mfgDate;
    private final String factoryId;
    private final Integer minCurrentMa;
    private final Integer maxCurrentMa;

    public St25dvDeviceInfo(String modelNumber, String versionNumber, String mfgDate,
            String factoryId, Integer minCurrentMa, Integer maxCurrentMa) {
        this.modelNumber = modelNumber == null ? "" : modelNumber;
        this.versionNumber = versionNumber == null ? "" : versionNumber;
        this.mfgDate = mfgDate == null ? "" : mfgDate;
        this.factoryId = factoryId == null ? "" : factoryId;
        this.minCurrentMa = minCurrentMa;
        this.maxCurrentMa = maxCurrentMa;
    }

    public static St25dvDeviceInfo empty() {
        return new St25dvDeviceInfo("", "", "", "", null, null);
    }

    public String getModelNumber() { return modelNumber; }
    public String getVersionNumber() { return versionNumber; }
    public String getMfgDate() { return mfgDate; }
    public String getFactoryId() { return factoryId; }
    public Integer getMinCurrentMa() { return minCurrentMa; }
    public Integer getMaxCurrentMa() { return maxCurrentMa; }

    public boolean isEmpty() {
        return modelNumber.trim().isEmpty() && versionNumber.trim().isEmpty()
            && mfgDate.trim().isEmpty() && factoryId.trim().isEmpty()
            && minCurrentMa == null && maxCurrentMa == null;
    }

    public boolean hasCurrentRange() {
        return minCurrentMa != null && maxCurrentMa != null;
    }

    @Override
    public String toString() {
        return String.format(
            "St25dvDeviceInfo(model=%s, version=%s, mfgDate=%s, factoryId=%s, minCurrentMa=%s, maxCurrentMa=%s)",
            modelNumber, versionNumber, mfgDate, factoryId, minCurrentMa, maxCurrentMa);
    }
}
