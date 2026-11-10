package com.oplus.oreality.audio;

import android.app.Application;
import android.content.SharedPreferences;
import android.media.AudioManager;

import com.oplus.oreality.audio.audio.AudioEffectController;
import com.oplus.oreality.audio.data.SettingsRepository;
import com.oplus.oreality.audio.data.SoundProfile;

public final class ORealityApplication extends Application {
    private AudioEffectController audioEffectController;
    private AudioManager audioManager;
    private SettingsRepository settingsRepository;
    private SharedPreferences.OnSharedPreferenceChangeListener settingsListener;

    @Override
    public void onCreate() {
        super.onCreate();
        settingsRepository = new SettingsRepository(this);
        audioManager = getSystemService(AudioManager.class);
        audioEffectController = new AudioEffectController(audioManager);
        observeSettings();
        applyCurrentSettings();
    }

    public AudioEffectController getAudioEffectController() {
        return audioEffectController;
    }

    public SettingsRepository getSettingsRepository() {
        return settingsRepository;
    }

    private void observeSettings() {
        settingsListener = (prefs, key) -> applyCurrentSettings();
        settingsRepository.registerListener(settingsListener);
    }

    public void refreshAudioEffects() {
        if (!settingsRepository.isEnabled()) {
            return;
        }
        audioEffectController.reapplyCurrentState();
    }

    private void applyCurrentSettings() {
        boolean enabled = settingsRepository.isEnabled();
        audioEffectController.setEnabled(enabled);
        if (enabled) {
            SoundProfile profile = settingsRepository.getProfile();
            audioEffectController.applyProfile(profile);
            audioEffectController.applyEqualizerGains(settingsRepository.getEqualizerGains(profile));
        }
    }

    @Override
    public void onTerminate() {
        if (settingsListener != null) {
            settingsRepository.unregisterListener(settingsListener);
        }
        audioEffectController.release();
        super.onTerminate();
    }
}
