package com.oplus.oreality.audio.audio;

import android.media.audiofx.AudioEffect;
import android.util.Log;

import com.oplus.oreality.audio.data.SoundProfile;

import java.util.UUID;

public final class OplusAudioXEffect {
    private static final String TAG = "OplusAudioXEffect";
    private static final int EFFECT_PRIORITY = 1;
    private static final int GLOBAL_SESSION_ID = 0;
    private static final int PARAM_AUDIOX_PROFILE = 0x100100bb;
    private static final int PARAM_AUDIOX_EQ_GAINS = 0x100100bc;
    private static final int PARAM_AUDIOX_EQ_ENABLE = 0x100100c9;
    private static final int EQ_BAND_COUNT = 10;
    private static final UUID EFFECT_UUID =
            UUID.fromString("41f6c0f4-5d8f-11ec-bf63-0242ac130002");

    private final AudioEffect effect;

    public OplusAudioXEffect() {
        effect = new AudioEffect(
                EFFECT_UUID,
                EFFECT_UUID,
                EFFECT_PRIORITY,
                GLOBAL_SESSION_ID);
    }

    public void setEffectEnabled(boolean enabled) {
        int result = effect.setEnabled(enabled);
        if (result != AudioEffect.SUCCESS) {
            Log.w(TAG, "AudioX setEnabled(" + enabled + ") returned " + result);
        }
    }

    public void setProfile(SoundProfile profile) {
        setParameterInt(PARAM_AUDIOX_PROFILE, profile.getAudioXValue());
    }

    public void setEqualizerGains(int volumeIndex, int[] gains) {
        if (gains == null || gains.length != EQ_BAND_COUNT) {
            Log.w(TAG, "AudioX EQ gains must contain " + EQ_BAND_COUNT + " bands");
            return;
        }

        boolean enabled = false;
        for (int gain : gains) {
            if (gain != 0) {
                enabled = true;
                break;
            }
        }
        setParameterBytes(PARAM_AUDIOX_EQ_ENABLE, intToBytes(enabled ? 1 : 0));

        byte[] payload = new byte[(EQ_BAND_COUNT + 2) * 4];
        writeInt(volumeIndex, payload, 0);
        writeInt(EQ_BAND_COUNT, payload, 4);
        for (int i = 0; i < gains.length; i++) {
            writeInt(scaleEqualizerGain(gains[i]), payload, 8 + (i * 4));
        }
        setParameterBytes(PARAM_AUDIOX_EQ_GAINS, payload);
    }

    public void release() {
        effect.release();
    }

    public static boolean isRegistered() {
        try {
            AudioEffect.Descriptor[] descriptors = AudioEffect.queryEffects();
            if (descriptors == null) {
                return false;
            }

            for (AudioEffect.Descriptor descriptor : descriptors) {
                if (EFFECT_UUID.equals(descriptor.uuid)) {
                    return true;
                }
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to query audio effects", e);
        }
        return false;
    }

    private void setParameterInt(int param, int value) {
        int result = effect.setParameter(param, value);
        if (result != AudioEffect.SUCCESS) {
            Log.w(TAG, "AudioX setParameter(0x" + Integer.toHexString(param)
                    + ", " + value + ") returned " + result);
        } else {
            Log.d(TAG, "AudioX setParameter(0x" + Integer.toHexString(param)
                    + ", " + value + ") succeeded");
        }
    }

    private void setParameterBytes(int param, byte[] value) {
        int result = effect.setParameter(param, value);
        if (result != AudioEffect.SUCCESS) {
            Log.w(TAG, "AudioX setParameter(0x" + Integer.toHexString(param)
                    + ", byte[" + value.length + "]) returned " + result);
        } else {
            Log.d(TAG, "AudioX setParameter(0x" + Integer.toHexString(param)
                    + ", byte[" + value.length + "]) succeeded");
        }
    }

    private static int scaleEqualizerGain(int gain) {
        return gain << 22;
    }

    private static byte[] intToBytes(int value) {
        byte[] bytes = new byte[4];
        writeInt(value, bytes, 0);
        return bytes;
    }

    private static void writeInt(int value, byte[] bytes, int offset) {
        bytes[offset] = (byte) (value & 0xff);
        bytes[offset + 1] = (byte) ((value >>> 8) & 0xff);
        bytes[offset + 2] = (byte) ((value >>> 16) & 0xff);
        bytes[offset + 3] = (byte) ((value >>> 24) & 0xff);
    }
}
