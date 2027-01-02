package org.telegram.ui;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import org.telegram.messenger.FileLog;

/** Asks for the fingerprint or the screen lock of the phone. */
public final class DevgramAuth {

    public static void ask(Activity activity, String title, Runnable onSuccess, Runnable onCancel) {
        if (!(activity instanceof FragmentActivity)) {
            onCancel.run();
            return;
        }
        final KeyguardManager keyguard = (KeyguardManager) activity.getSystemService(Context.KEYGUARD_SERVICE);
        if (keyguard == null || !keyguard.isDeviceSecure()) {
            Toast.makeText(activity, "Set a screen lock on your phone first", Toast.LENGTH_LONG).show();
            try {
                activity.startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
            } catch (Exception e) {
                FileLog.e(e);
            }
            onCancel.run();
            return;
        }
        try {
            final BiometricPrompt prompt = new BiometricPrompt((FragmentActivity) activity, ContextCompat.getMainExecutor(activity), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationError(int code, @NonNull CharSequence message) {
                    onCancel.run();
                }

                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    onSuccess.run();
                }
            });
            prompt.authenticate(new BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setDeviceCredentialAllowed(true)
                    .build());
        } catch (Exception e) {
            FileLog.e(e);
            onCancel.run();
        }
    }
}
