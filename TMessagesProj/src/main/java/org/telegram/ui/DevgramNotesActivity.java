package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DevgramLock;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** A notepad encrypted with its own password, separate from the screen lock. */
public class DevgramNotesActivity extends BaseFragment {

    private LinearLayout layout;
    private EditText editor;
    private SecretKey key;
    private byte[] salt;
    private int generation;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Private notes");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        generation = DevgramLock.generation;
        layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(16), AndroidUtilities.dp(20), AndroidUtilities.dp(16));
        final ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scroll.addView(layout);
        fragmentView = scroll;
        if (prefs(context).contains("data")) {
            showUnlock();
        } else {
            showNewPassword("");
        }
        return fragmentView;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("devgram_notes", Context.MODE_PRIVATE);
    }

    private void showUnlock() {
        layout.removeAllViews();
        editor = null;
        final EditText password = passwordField("Notes password");
        button("Open", () -> {
            final SharedPreferences prefs = prefs(layout.getContext());
            try {
                final byte[] storedSalt = decode(prefs.getString("salt", ""));
                final SecretKey tried = derive(password.getText().toString(), storedSalt);
                final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.DECRYPT_MODE, tried, new GCMParameterSpec(128, decode(prefs.getString("iv", ""))));
                final String text = new String(cipher.doFinal(decode(prefs.getString("data", ""))), StandardCharsets.UTF_8);
                key = tried;
                salt = storedSalt;
                showEditor(text);
            } catch (Exception e) {
                // a wrong password fails the authentication tag
                toast("Wrong password");
            }
        });
        button("Forgot password (erases notes)", () -> showDialog(new AlertDialog.Builder(getParentActivity())
                .setTitle("Erase notes?")
                .setMessage("The notes cannot be recovered without the password.")
                .setPositiveButton("Erase", (dialog, which) -> {
                    prefs(layout.getContext()).edit().clear().apply();
                    showNewPassword("");
                })
                .setNegativeButton("Cancel", null)
                .create()));
    }

    private void showNewPassword(String text) {
        layout.removeAllViews();
        editor = null;
        final EditText first = passwordField("New notes password (4 or more characters)");
        final EditText second = passwordField("Repeat password");
        button("Set password", () -> {
            final String value = first.getText().toString();
            if (value.length() < 4 || !value.equals(second.getText().toString())) {
                toast("Passwords must match and have 4 or more characters");
                return;
            }
            try {
                final byte[] newSalt = new byte[16];
                new SecureRandom().nextBytes(newSalt);
                key = derive(value, newSalt);
                salt = newSalt;
                save(text);
                showEditor(text);
            } catch (GeneralSecurityException e) {
                FileLog.e(e);
                toast("Could not set the password");
            }
        });
    }

    private void showEditor(String text) {
        layout.removeAllViews();
        button("Change password", () -> {
            final String current = editor.getText().toString();
            save(current);
            showNewPassword(current);
        });
        editor = new EditText(layout.getContext());
        editor.setText(text);
        editor.setHint("Write your notes here");
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editor.setBackground(null);
        editor.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        editor.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        layout.addView(editor, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));
    }

    private void save(String text) {
        if (key == null || fragmentView == null) {
            return;
        }
        try {
            final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            final byte[] data = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
            prefs(fragmentView.getContext()).edit()
                    .putString("salt", encode(salt))
                    .putString("iv", encode(cipher.getIV()))
                    .putString("data", encode(data))
                    .apply();
        } catch (GeneralSecurityException e) {
            FileLog.e(e);
            toast("Could not save the notes");
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (editor != null) {
            save(editor.getText().toString());
        }
    }

    @Override
    public void onFragmentDestroy() {
        if (editor != null) {
            save(editor.getText().toString());
        }
        super.onFragmentDestroy();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (generation != DevgramLock.generation) {
            finishFragment(); // the app was left: ask for the password again
        }
    }

    private static SecretKey derive(String password, byte[] salt) throws GeneralSecurityException {
        final PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120_000, 256);
        return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded(), "AES");
    }

    private static String encode(byte[] bytes) {
        return Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    private static byte[] decode(String value) {
        return Base64.decode(value, Base64.NO_WRAP);
    }

    private EditText passwordField(String hint) {
        final EditText field = new EditText(layout.getContext());
        field.setHint(hint);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        field.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        layout.addView(field, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return field;
    }

    private void button(String title, Runnable action) {
        final TextView view = new TextView(layout.getContext());
        view.setText(title);
        view.setTextSize(16);
        view.setTypeface(AndroidUtilities.bold());
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        view.setPadding(0, AndroidUtilities.dp(14), 0, AndroidUtilities.dp(14));
        view.setOnClickListener(v -> action.run());
        layout.addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void toast(String text) {
        if (getParentActivity() != null) {
            Toast.makeText(getParentActivity(), text, Toast.LENGTH_SHORT).show();
        }
    }
}
