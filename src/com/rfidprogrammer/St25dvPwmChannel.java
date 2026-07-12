package com.rfidprogrammer;

/**
 * Decoded contents of one ST25DV02K-W1 PWM_CTRL block (0xF8 = PWM1/Channel A,
 * 0xF9 = PWM2/Channel B). Layout per datasheet Table 6/Table 8, packed as a
 * little-endian 32-bit word: bit31 = enable, bits30-16 = pulse width (15-bit),
 * bits14-0 = period (15-bit). Mirrors the CDI mobile app's PwmChannelConfig.
 */
public class St25dvPwmChannel {
    /** ST25DV02K-W1 internal PWM clock: 16 MHz. Verified: period=16000 → 1 kHz. */
    public static final int BASE_FREQUENCY_HZ = 16_000_000;

    private final boolean enabled;
    private final int pulseWidth;
    private final int period;

    public St25dvPwmChannel(boolean enabled, int pulseWidth, int period) {
        this.enabled = enabled;
        this.pulseWidth = pulseWidth;
        this.period = period;
    }

    public static St25dvPwmChannel fromBlockBytes(byte[] naturalOrderBytes) {
        if (naturalOrderBytes == null || naturalOrderBytes.length != 4) {
            throw new IllegalArgumentException("PWM_CTRL block must be exactly 4 bytes");
        }
        long data = (naturalOrderBytes[0] & 0xFFL)
            | ((naturalOrderBytes[1] & 0xFFL) << 8)
            | ((naturalOrderBytes[2] & 0xFFL) << 16)
            | ((naturalOrderBytes[3] & 0xFFL) << 24);

        boolean isEnabled = ((data >> 31) & 0x1) == 1;
        int pulseWidthVal = (int) ((data >> 16) & 0x7FFF);
        int periodVal = (int) (data & 0x7FFF);
        return new St25dvPwmChannel(isEnabled, pulseWidthVal, periodVal);
    }

    public boolean isEnabled() { return enabled; }
    public int getPulseWidth() { return pulseWidth; }
    public int getPeriod() { return period; }

    public double getDutyCyclePercent() {
        if (period == 0) return 0.0;
        double percent = (pulseWidth / (double) period) * 100.0;
        return Math.max(0.0, Math.min(100.0, percent));
    }

    public double getFrequencyHz() {
        if (period == 0) return 0.0;
        return BASE_FREQUENCY_HZ / (double) period;
    }

    /**
     * Maps this channel's duty cycle onto a device-specific current range, matching
     * the mobile app's OutputCurrentControl._calculateCurrent(). Returns null if either
     * bound is unavailable (the tag has no Min/Max Current records).
     */
    public Integer calculateCurrentMa(Integer minCurrentMa, Integer maxCurrentMa) {
        if (minCurrentMa == null || maxCurrentMa == null) {
            return null;
        }
        if (period == 0) {
            return minCurrentMa;
        }
        double dutyCyclePercent = (pulseWidth / (double) period) * 100.0;
        int currentRange = maxCurrentMa - minCurrentMa;
        double calculatedCurrent = minCurrentMa + (dutyCyclePercent / 100.0 * currentRange);
        long rounded = Math.round(calculatedCurrent);
        return (int) Math.max(minCurrentMa, Math.min(maxCurrentMa, rounded));
    }

    /**
     * Returns a copy of this channel with pulse width adjusted so its duty cycle maps
     * to [targetCurrentMa] under [minCurrentMa]/[maxCurrentMa] - the algebraic inverse
     * of calculateCurrentMa(), so writing the result back and reading it again
     * reproduces the same current. Enabled/period are preserved unchanged.
     */
    public St25dvPwmChannel withTargetCurrentMa(int targetCurrentMa, int minCurrentMa, int maxCurrentMa) {
        int clampedCurrent = Math.max(minCurrentMa, Math.min(maxCurrentMa, targetCurrentMa));
        int currentRange = maxCurrentMa - minCurrentMa;

        int newPulseWidth;
        if (period == 0 || currentRange == 0) {
            newPulseWidth = 0;
        } else {
            double dutyCyclePercent = ((clampedCurrent - minCurrentMa) / (double) currentRange) * 100.0;
            long rounded = Math.round(dutyCyclePercent / 100.0 * period);
            newPulseWidth = (int) Math.max(0, Math.min(period, rounded));
        }
        return new St25dvPwmChannel(enabled, newPulseWidth, period);
    }

    /** Packs this channel back into a 4-byte block in natural (physical address) order. */
    public byte[] toBlockBytes() {
        long data = 0;
        if (enabled) {
            data |= (1L << 31);
        }
        data |= ((long) (pulseWidth & 0x7FFF) << 16);
        data |= (period & 0x7FFF);

        return new byte[] {
            (byte) (data & 0xFF),
            (byte) ((data >> 8) & 0xFF),
            (byte) ((data >> 16) & 0xFF),
            (byte) ((data >> 24) & 0xFF)
        };
    }

    @Override
    public String toString() {
        return String.format("St25dvPwmChannel(enabled=%s, pulseWidth=%d, period=%d)",
            enabled, pulseWidth, period);
    }
}
