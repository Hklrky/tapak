package com.tapak.tracker;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.AnimationDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private Button btnLoginEmail, btnRegisterEmail, btnGoogleSignIn, btnGoogleHelp;
    private ProgressBar progressAuth;
    private View glassCard;

    private FirebaseAuthHelper authHelper;
    private boolean isNavigatingToMain = false;

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                setLoading(false);
                try {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                        GoogleSignInAccount account = task.getResult(ApiException.class);
                        if (account != null && account.getIdToken() != null && authHelper != null) {
                            setLoading(true);
                            authHelper.firebaseAuthWithGoogle(account.getIdToken(), new FirebaseAuthHelper.AuthCallback() {
                                @Override
                                public void onSuccess(FirebaseUser user, boolean isNewUser) {
                                    setLoading(false);
                                    Toast.makeText(
                                            LoginActivity.this,
                                            isNewUser ? "Akun Google terdaftar & masuk!" : "Selamat datang di TAPAK!",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                    openMainActivity();
                                }

                                @Override
                                public void onError(String message) {
                                    setLoading(false);
                                    Toast.makeText(LoginActivity.this, "Error: " + message, Toast.LENGTH_LONG).show();
                                }
                            });
                        } else {
                            // v2.0.2 (FIXES.md #30): token kosong = requestIdToken
                            // tidak terpasang (web client ID hilang) — bukan salah user.
                            Toast.makeText(this, "Token Google kosong. Web client ID tidak ditemukan — lihat 'Kenapa Google Login gagal?'.", Toast.LENGTH_LONG).show();
                            showGoogleHelpDialog();
                        }
                    } else if (result.getResultCode() == RESULT_CANCELED) {
                        // v2.0.2: RESULT_CANCELED belum tentu user yang membatalkan.
                        // Kode 10 (DEVELOPER_ERROR, mis. SHA-1 belum terdaftar di
                        // Firebase) juga berakhir di sini tanpa pesan yang jelas.
                        Toast.makeText(this, "Login Google dibatalkan / gagal dibuka. Ketuk 'Kenapa Google Login gagal?' untuk memeriksa.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Login Google dibatalkan.", Toast.LENGTH_SHORT).show();
                    }
                } catch (ApiException e) {
                    // v2.0.2: terjemahkan kode status Google ke Bahasa Indonesia,
                    // bukan sekadar angka — supaya user tahu apa yang harus diperbaiki.
                    Toast.makeText(this, googleErrorMessage(e.getStatusCode()), Toast.LENGTH_LONG).show();
                    if (e.getStatusCode() == 10) showGoogleHelpDialog();
                } catch (Exception e) {
                    Toast.makeText(this, "Kendala saat memproses login Google.", Toast.LENGTH_LONG).show();
                }
            }
    );

    /** Pesan Bahasa Indonesia untuk kode status Google Sign-In. */
    private static String googleErrorMessage(int statusCode) {
        switch (statusCode) {
            case 10: // DEVELOPER_ERROR
                return "Google Login gagal (kode 10): konfigurasi belum cocok — biasanya SHA-1 keystore belum didaftarkan di Firebase, atau google-services.json sudah lama. Lihat 'Kenapa Google Login gagal?'.";
            case 7: // NETWORK_ERROR
                return "Google Login gagal (kode 7): tidak ada koneksi internet. Periksa sinyal/Wi-Fi lalu coba lagi.";
            case 8: // INTERNAL_ERROR
                return "Google Login gagal (kode 8): kesalahan internal Google Play Services. Coba lagi sebentar lagi.";
            case 12501: // SIGN_IN_CANCELLED
                return "Login Google dibatalkan.";
            case 12500: // SIGN_IN_FAILED
                return "Google Login gagal (kode 12500). Coba lagi, atau pakai login email.";
            case 4: // SIGN_IN_REQUIRED
                return "Google Login gagal (kode 4): akun Google belum dipilih. Coba lagi.";
            default:
                return "Google Sign-In gagal (kode " + statusCode + "). Lihat 'Kenapa Google Login gagal?'.";
        }
    }

    /** Dialog checklist di dalam aplikasi — tanpa secret apa pun. */
    private void showGoogleHelpDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Kenapa Google Login gagal?")
                .setMessage("Yang paling sering terjadi:\n\n"
                        + "1. SHA-1 keystore belum didaftarkan di Firebase. "
                        + "Keystore debug dan keystore release punya SHA-1 yang BERBEDA — keduanya harus ada di Firebase Console > Project settings > Your apps.\n\n"
                        + "2. google-services.json di aplikasi sudah lama. Download yang terbaru dari Firebase Console lalu ganti file app/google-services.json.\n\n"
                        + "3. OAuth consent screen belum diisi (nama app + email support), atau akunmu belum jadi test user saat status masih Testing.\n\n"
                        + "4. Package name tidak sama: harus com.tapak.tracker di Firebase dan di aplikasi.\n\n"
                        + "Panduan lengkap langkah demi langkah ada di docs/GOOGLE_LOGIN.md di repo TAPAK.")
                .setPositiveButton("Mengerti", null)
                .show();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_login);
            applyWindowInsets();

            glassCard = findViewById(R.id.glassCard);
            etEmail = findViewById(R.id.etEmail);
            etPassword = findViewById(R.id.etPassword);
            btnLoginEmail = findViewById(R.id.btnLoginEmail);
            btnRegisterEmail = findViewById(R.id.btnRegisterEmail);
            btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
            btnGoogleHelp = findViewById(R.id.btnGoogleHelp);
            progressAuth = findViewById(R.id.progressAuth);

            // v2.1.0: latar gradient beranimasi + logo mengambang + kartu meluncur masuk.
            try {
                View loginRoot = findViewById(R.id.loginRoot);
                if (loginRoot != null && loginRoot.getBackground() instanceof AnimationDrawable) {
                    AnimationDrawable animBg = (AnimationDrawable) loginRoot.getBackground();
                    animBg.setEnterFadeDuration(1500);
                    animBg.setExitFadeDuration(1500);
                    animBg.start();
                }
            } catch (Exception ignored) {
            }
            UiAnimations.floatLoop(findViewById(R.id.logoOrb), 8f, 2600);
            UiAnimations.floatLoop(findViewById(R.id.tvLogoTitle), 5f, 3000);
            if (glassCard != null) {
                glassCard.setAlpha(0f);
                glassCard.setTranslationY(60f);
                glassCard.animate().alpha(1f).translationY(0f)
                        .setStartDelay(120).setDuration(500)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }
            UiAnimations.pressScale(btnGoogleSignIn);
            UiAnimations.pressScale(btnLoginEmail);
            UiAnimations.pressScale(btnRegisterEmail);

            try {
                authHelper = new FirebaseAuthHelper(this);
                FirebaseUser currentUser = authHelper.getCurrentUser();
                if (currentUser != null) {
                    openMainActivity();
                    return;
                }
            } catch (Exception e) {
                Toast.makeText(this, "Firebase belum aktif/siap.", Toast.LENGTH_SHORT).show();
            }

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    try {
                        new LiveUpdateManager(LoginActivity.this).checkForUpdate();
                    } catch (Exception ignored) {
                    }
                }
            }, 800L);

            if (btnGoogleHelp != null) {
                btnGoogleHelp.setOnClickListener(v -> showGoogleHelpDialog());
            }

            if (btnGoogleSignIn != null) {
                btnGoogleSignIn.setOnClickListener(v -> {
                    if (authHelper == null) {
                        Toast.makeText(this, "Layanan login belum siap.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    // v2.0.2 (FIXES.md #30): tanpa web client ID, requestIdToken
                    // tidak terpasang dan login pasti gagal tanpa token — jangan
                    // buka pemilih akun yang hasilnya sudah pasti gagal.
                    if (!authHelper.hasWebClientId()) {
                        Toast.makeText(this, "Web client ID tidak ditemukan (google-services.json lama/hilang).", Toast.LENGTH_LONG).show();
                        showGoogleHelpDialog();
                        return;
                    }
                    setLoading(true);
                    try {
                        googleSignInLauncher.launch(authHelper.getGoogleSignInIntent());
                    } catch (Exception e) {
                        setLoading(false);
                        Toast.makeText(this, "Gagal membuka Google Sign-In.", Toast.LENGTH_LONG).show();
                    }
                });
            }

            if (btnLoginEmail != null) {
                btnLoginEmail.setOnClickListener(v -> handleEmail(false));
            }
            if (btnRegisterEmail != null) {
                btnRegisterEmail.setOnClickListener(v -> handleEmail(true));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error awal aplikasi: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void handleEmail(boolean isRegister) {
        if (authHelper == null) {
            Toast.makeText(this, "Layanan autentikasi belum siap.", Toast.LENGTH_SHORT).show();
            return;
        }
        String email = etEmail != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword != null ? etPassword.getText().toString().trim() : "";

        // BUG LAMA: hanya cek email tidak kosong — "abc" lolos lalu gagal di
        // Firebase dengan pesan yang membingungkan. Sekarang validasi format.
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() || password.length() < 6) {
            Toast.makeText(this, "Isi email valid & password minimal 6 karakter", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        FirebaseAuthHelper.AuthCallback cb = new FirebaseAuthHelper.AuthCallback() {
            @Override
            public void onSuccess(FirebaseUser user, boolean isNewUser) {
                setLoading(false);
                Toast.makeText(
                        LoginActivity.this,
                        isNewUser ? "Akun berhasil didaftarkan!" : "Berhasil masuk!",
                        Toast.LENGTH_SHORT
                ).show();
                openMainActivity();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, "Gagal: " + message, Toast.LENGTH_LONG).show();
            }
        };

        if (isRegister) {
            authHelper.registerWithEmail(email, password, cb);
        } else {
            authHelper.signInWithEmail(email, password, cb);
        }
    }

    private void applyWindowInsets() {
        // v2.0.2 (FIXES.md #29): sama seperti MainActivity — targetSdk 35
        // memaksa edge-to-edge di Android 15, jadi kartu login diberi
        // padding status bar di atas dan navigation bar di bawah.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        View root = findViewById(R.id.loginRoot);
        if (root == null) return;
        final int padTop = root.getPaddingTop();
        final int padBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sb = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets nb = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            root.setPadding(root.getPaddingLeft(), padTop + sb.top,
                    root.getPaddingRight(), padBottom + nb.bottom);
            return insets;
        });
    }

    private void setLoading(boolean loading) {
        if (progressAuth != null) {
            progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (btnGoogleSignIn != null) btnGoogleSignIn.setEnabled(!loading);
        if (btnGoogleHelp != null) btnGoogleHelp.setEnabled(!loading);
        if (btnLoginEmail != null) btnLoginEmail.setEnabled(!loading);
        if (btnRegisterEmail != null) btnRegisterEmail.setEnabled(!loading);
    }

    private void openMainActivity() {
        if (isNavigatingToMain || isFinishing() || isDestroyed()) return;
        isNavigatingToMain = true;
        try {
            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            // v2.1.0: transisi halus masuk ke halaman utama.
            overridePendingTransition(R.anim.slide_in_right, R.anim.fade_out);
            finish();
        } catch (Exception e) {
            isNavigatingToMain = false;
            Toast.makeText(this, "Gagal membuka halaman utama.", Toast.LENGTH_LONG).show();
        }
    }
}
