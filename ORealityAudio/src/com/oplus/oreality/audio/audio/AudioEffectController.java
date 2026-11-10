package com.oplus.oreality.audio.audio;

import android.media.AudioManager;
import android.util.Log;

import com.oplus.oreality.audio.data.SoundProfile;

public final class AudioEffectController {
    private static final String TAG = "AudioEffectController";

    private final AudioManager audioManager;
    private OplusAudioXEffect audioXEffect;
    private boolean currentEnabled;
    private SoundProfile currentProfile = SoundProfile.SMART;
    private int[] currentEqualizerGains = new int[10];

    public AudioEffectController(AudioManager audioManager) {
        this.audioManager = audioManager;
    }

    public void setEnabled(boolean enabled) {
        currentEnabled = enabled;
        OplusAudioXEffect effect = ensureAudioXEffect();
        if (effect == null) {
            return;
        }

        try {
            effect.setEffectEnabled(enabled);
            if (enabled) {
                effect.setProfile(currentProfile);
                effect.setEqualizerGains(getMusicVolumeIndex(), currentEqualizerGains);
            }
        } catch (RuntimeException e) {
            Log.e(TAG, "Error setting effects enabled: " + enabled, e);
        }
    }

    public void applyProfile(SoundProfile profile) {
        currentProfile = profile;
        Log.d(TAG, "Applying profile: " + profile);
        if (!currentEnabled) {
            return;
        }

        OplusAudioXEffect effect = ensureAudioXEffect();
        if (effect != null) {
            effect.setProfile(profile);
        }
    }

    public void applyEqualizerGains(int[] gains) {
        if (gains == null || gains.length != currentEqualizerGains.length) {
            return;
        }
        currentEqualizerGains = gains.clone();
        Log.d(TAG, "Applying EQ gains");
        if (!currentEnabled) {
            return;
        }

        OplusAudioXEffect effect = ensureAudioXEffect();
        if (effect != null) {
            effect.setEqualizerGains(getMusicVolumeIndex(), currentEqualizerGains);
        }
    }

    public void reapplyCurrentState() {
        setEnabled(currentEnabled);
        if (currentEnabled) {
            applyProfile(currentProfile);
            applyEqualizerGains(currentEqualizerGains);
        }
    }

    public void release() {
        if (audioXEffect != null) {
            audioXEffect.release();
            audioXEffect = null;
        }
    }

    private int getMusicVolumeIndex() {
        if (audioManager == null) {
            return 0;
        }
        int volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
        int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        if (maxVolume > 100) {
            volume /= 10;
        }
        return volume;
    }

    private OplusAudioXEffect ensureAudioXEffect() {
        if (audioXEffect != null) {
            return audioXEffect;
        }

        if (!OplusAudioXEffect.isRegistered()) {
            Log.w(TAG, "AudioX effect is not registered in audio_effects config");
            return null;
        }

        try {
            audioXEffect = new OplusAudioXEffect();
            Log.i(TAG, "AudioX global effect initialized");
            return audioXEffect;
        } catch (RuntimeException e) {
            Log.e(TAG, "Failed to initialize AudioX global effect", e);
            return null;
        }
    }
}
