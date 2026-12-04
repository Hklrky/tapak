package com.tapak.tracker;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * TAPAK v2.0 — MainActivity.
 *
 * BUG YANG DIPERBAIKI (lihat FIXES.md):
 * 1. GPS listener tidak pernah dilepas -> onDestroy() kini removeUpdates,
 *    MyLocation overlay dimatikan, mapView.onDetach(), Handler & TTS dilepas.
 * 2. loadActivities: Gson "null"/rusak -> NPE di mana-mana. Sekarang lewat
 *    ActivityStore.load() yang tidak pernah kembalikan null dan mencadangkan
 *    data rusak.
 * 3. Adapter position NO_POSITION (-1) -> IndexOutOfBounds. Dicek di adapter.
 * 4. "Lanjut Rekam" di dialog simpan tidak memulihkan segmentStartRealtimeMs
 *    -> waktu berhenti dihitung. Sekarang dipulihkan.
 * 5. "Total mingguan" menjumlah SEMUA riwayat -> kini StatsCalculator hanya
 *    minggu ini (ISO week, Senin awal).
 * 6. Hanya GPS_PROVIDER, tanpa fallback & tanpa filter akurasi -> kini
 *    GPS + NETWORK, titik akurasi >50 m ditolak, peringatan "GPS Lemah".
 * 7. Interval GPS 2 dtk/3 m -> kini 1 dtk/2 m saat aktif (hemat baterai:
 *    5 dtk/10 m bila mode hemat aktif).
 * 8. export GPX: judul tidak di-escape XML + API storage deprecated ->
 *    GpxUtil.escapeXml + tulis ke getExternalFilesDir + bagikan FileProvider.
 * 9. LiveUpdateManager hanya buka browser -> UpdateChecker + notifikasi
 *    global + download & instal di dalam aplikasi + verifikasi SHA-256.
 * 10. bg_liquid_glass_pill.xml berisi layout (bukan drawable) -> diperbaiki
 *     jadi shape pill yang benar.
 * 11. proguard-rules.pro dirujuk di build.gradle tapi filenya tidak ada ->
 *     file ditambahkan.
 */
public class MainActivity extends AppCompatActivity implements LocationListener {

    private static final int REQ_LOCATION = 101;
    private static final int REQ_NOTIFICATION = 102;
    private static final double WEEKLY_GOAL_KM = 20.0;
    private static final float MIN_ACCURACY_M = 50f; // tolak titik GPS jelek
    private static final long AUTO_PAUSE_AFTER_MS = 10_000L;

    private MapView mapView;
    private final List<Polyline> routeSegments = new ArrayList<>();
    private Marker startMarker, finishMarker;
    private org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay myLocationOverlay;
    private LocationManager locationManager;
    private boolean locationUpdatesActive = false;

    private TextView tvGpsStatus, tvDuration, tvDistance, tvPace, tvCalories,
            tvSpeed, tvEta, tvSplit, tvWeeklyTotal, tvWeeklyStreak,
            tvMonthlyTotal, tvDailyGoal, tvBadges;
    private ProgressBar pbWeeklyGoal;
    private Button btnStartPause, btnFinish, btnTabRecord, btnTabFeed,
            btnSettings, btnUpdate, btnLock, btnUnlock, btnPhoto;
    // v2.0.2: layoutRecord kini ConstraintLayout (bukan LinearLayout) —
    // dideklarasi sebagai View supaya findViewById tidak ClassCastException.
    private View layoutRecord;
    private LinearLayout layoutFeed, layoutLock;
    private RadioGroup rgSportType, rgFilter;
    private RecyclerView rvFeed;
    private EditText etSearch;

    private boolean isTracking = false;
    private boolean isPaused = false;
    private long accumulatedElapsedMs = 0L;
    private long segmentStartRealtimeMs = 0L;
    private double totalDistanceMeters = 0.0;
    private double elevationGainM = 0.0;
    private Location lastLocation = null;
    private final List<GeoPoint> routePoints = new ArrayList<>();
    private final List<Double> splitsSeconds = new ArrayList<>();
    private long splitStartElapsedSec = 0L;
    private double lastSplitKm = 0.0;
    private int announcedKm = 0;
    private long lastMoveMs = 0L;
    private boolean autoPaused = false;
    private String pendingPhotoUri = "";
    // v2.1.0: animasi angka jarak yang mulus.
    private double lastShownDistKm = -1;
    private ValueAnimator distanceAnimator;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private List<ActivityModel> activityList = new ArrayList<>();
    private ActivityAdapter adapter;

    private SettingsManager settings;
    private ActivityStore store;
    private Achievements achievements;
    private VoiceFeedback voice;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isTracking && !isPaused) {
                updateLiveStatsUI();
                checkAutoPause();
                timerHandler.postDelayed(this, settings != null && settings.batterySaver() ? 2000 : 1000);
            }
        }
    };

    private final ActivityResultLauncher<Intent> importGpxLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null
                        && result.getData().getData() != null) {
                    importGpxFromUri(result.getData().getData());
                }
            });

    private final ActivityResultLauncher<Intent> restoreLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null
                        && result.getData().getData() != null) {
                    restoreFromUri(result.getData().getData());
                }
            });

    private Uri pendingPhotoCaptureUri = null;
    private final ActivityResultLauncher<Intent> photoLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && pendingPhotoCaptureUri != null) {
                    pendingPhotoUri = pendingPhotoCaptureUri.toString();
                    Toast.makeText(this, "Foto dilampirkan ke aktivitas ini.", Toast.LENGTH_SHORT).show();
                }
            });

    private long getCurrentElapsedSeconds() {
        long totalMs = accumulatedElapsedMs;
        if (isTracking && !isPaused && segmentStartRealtimeMs > 0L) {
            totalMs += Math.max(0L, SystemClock.elapsedRealtime() - segmentStartRealtimeMs);
        }
        return totalMs / 1000L;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settings = new SettingsManager(this);
        store = new ActivityStore(this);
        achievements = new Achievements(this);
        voice = new VoiceFeedback(this);
        voice.setEnabled(settings.voiceFeedback());

        // Cache tile offline OSMDroid (peta tetap bisa dipakai tanpa internet).
        try {
            File base = new File(getExternalFilesDir(null), "osmdroid");
            Configuration.getInstance().setOsmdroidBasePath(base);
            Configuration.getInstance().setOsmdroidTileCache(new File(base, "tiles"));
        } catch (Exception ignored) {
        }
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_main);
        applyWindowInsets();
        applyTheme();

        initViews();
        setupMap();
        loadActivities();
        setupListeners();
        playEntranceAnimations();
        checkLocationPermission();
        requestNotificationPermission();

        // Update realtime: cek saat dibuka + jadwalkan WorkManager 6 jam.
        UpdateNotificationHelper.createChannels(this);
        UpdateCheckWorker.schedule(this);
        ReminderWorker.schedule(this);
        new UpdateChecker(this).checkAndShowDialog(this);

        // Dibuka dari aksi "Download" di notifikasi update.
        handlePendingUpdate(getIntent());
        // Sinkronisasi riwayat tidak memblokir UI: sudah di ActivityStore (apply async).
        TapakWidget.updateAll(this);
    }

    private void handlePendingUpdate(Intent intent) {
        if (intent == null) return;
        String apk = intent.getStringExtra("pending_update_apk");
        if (apk == null || apk.isEmpty()) return;
        UpdateChecker.UpdateInfo info = new UpdateChecker.UpdateInfo();
        info.apkUrl = apk;
        info.sha256 = intent.getStringExtra("pending_update_sha256");
        info.versionName = intent.getStringExtra("pending_update_version");
        ApkInstaller.downloadAndInstall(this, info);
    }

    private void applyWindowInsets() {
        // v2.0.2 (FIXES.md #29): targetSdk 35 memaksa edge-to-edge di
        // Android 15 — status bar & navigation bar jadi transparan dan
        // konten digambar di belakangnya, jadi setStatusBarColor saja
        // tidak cukup. Tanpa ini header (pill GPS + tombol Update)
        // tertutup jam / ikon sistem di atas, dan bottom nav tertutup
        // gesture bar di bawah. Padding dasar dicatat dulu supaya
        // listener yang dipanggil berulang tidak menumpuk padding.
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        View root = findViewById(R.id.rootMain);
        View header = findViewById(R.id.headerLayout);
        View bottomNav = findViewById(R.id.bottomNav);
        if (root == null) return;
        final int headerPadTop = header != null ? header.getPaddingTop() : 0;
        final int headerPadBottom = header != null ? header.getPaddingBottom() : 0;
        final int navPadTop = bottomNav != null ? bottomNav.getPaddingTop() : 0;
        final int navPadBottom = bottomNav != null ? bottomNav.getPaddingBottom() : 0;
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sb = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets nb = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            if (header != null) {
                header.setPadding(header.getPaddingLeft(), headerPadTop + sb.top,
                        header.getPaddingRight(), headerPadBottom);
            }
            if (bottomNav != null) {
                bottomNav.setPadding(bottomNav.getPaddingLeft(), navPadTop,
                        bottomNav.getPaddingRight(), navPadBottom + nb.bottom);
            }
            return insets;
        });
    }

    private void applyTheme() {
        // Tema gelap modern default; terang bila pengguna memilih.
        // (Warna detail diatur di colors.xml / themes.xml; di sini hanya
        //  memastikan status bar gelap senada.)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#050807"));
        }
    }

    private void initViews() {
        mapView = findViewById(R.id.mapView);
        tvGpsStatus = findViewById(R.id.tvGpsStatus);
        tvDuration = findViewById(R.id.tvDuration);
        tvDistance = findViewById(R.id.tvDistance);
        tvPace = findViewById(R.id.tvPace);
        tvCalories = findViewById(R.id.tvCalories);
        tvSpeed = findViewById(R.id.tvSpeed);
        tvEta = findViewById(R.id.tvEta);
        tvSplit = findViewById(R.id.tvSplit);
        tvWeeklyTotal = findViewById(R.id.tvWeeklyTotal);
        tvWeeklyStreak = findViewById(R.id.tvWeeklyStreak);
        tvMonthlyTotal = findViewById(R.id.tvMonthlyTotal);
        tvDailyGoal = findViewById(R.id.tvDailyGoal);
        tvBadges = findViewById(R.id.tvBadges);
        pbWeeklyGoal = findViewById(R.id.pbWeeklyGoal);

        btnStartPause = findViewById(R.id.btnStartPause);
        btnFinish = findViewById(R.id.btnFinish);
        btnTabRecord = findViewById(R.id.btnTabRecord);
        btnTabFeed = findViewById(R.id.btnTabFeed);
        btnSettings = findViewById(R.id.btnSettings);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnLock = findViewById(R.id.btnLock);
        btnUnlock = findViewById(R.id.btnUnlock);
        btnPhoto = findViewById(R.id.btnPhoto);

        layoutRecord = findViewById(R.id.layoutRecord);
        layoutFeed = findViewById(R.id.layoutFeed);
        layoutLock = findViewById(R.id.layoutLock);
        rgSportType = findViewById(R.id.rgSportType);
        rgFilter = findViewById(R.id.rgFilter);
        rvFeed = findViewById(R.id.rvFeed);
        etSearch = findViewById(R.id.etSearch);
    }

    private void logoutToLogin() {
        new FirebaseAuthHelper(this).signOut();
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(17.0);
        applyNightMap();

        myLocationOverlay = new org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay(
                new org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider(this), mapView);
        myLocationOverlay.enableMyLocation();
        myLocationOverlay.enableFollowLocation();
        mapView.getOverlays().add(myLocationOverlay);
    }

    private void applyNightMap() {
        try {
            org.osmdroid.views.overlay.TilesOverlay tiles =
                    mapView.getOverlayManager().getTilesOverlay();
            if (settings.nightMap()) {
                tiles.setColorFilter(new android.graphics.PorterDuffColorFilter(
                        Color.argb(90, 0, 0, 40), android.graphics.PorterDuff.Mode.DARKEN));
            } else {
                tiles.setColorFilter(null);
            }
        } catch (Exception ignored) {
        }
    }

    /** Polyline bergradasi: tiap segmen diwarnai menurut kecepatan. */
    private void addRouteSegment(GeoPoint from, GeoPoint to, double speedKmh) {
        Polyline seg = new Polyline();
        List<GeoPoint> pts = new ArrayList<>();
        pts.add(from);
        pts.add(to);
        seg.setPoints(pts);
        int color = speedKmh < 6 ? Color.parseColor("#22C55E")
                : speedKmh < 12 ? Color.parseColor("#A3E635")
                : Color.parseColor("#FC4C02");
        seg.getOutlinePaint().setColor(color);
        seg.getOutlinePaint().setStrokeWidth(12f);
        seg.getOutlinePaint().setStrokeCap(Paint.Cap.ROUND);
        mapView.getOverlays().add(seg);
        routeSegments.add(seg);
    }

    private void placeStartFinishMarkers() {
        try {
            if (startMarker != null) mapView.getOverlays().remove(startMarker);
            if (finishMarker != null) mapView.getOverlays().remove(finishMarker);
            if (routePoints.isEmpty()) return;
            startMarker = new Marker(mapView);
            startMarker.setPosition(routePoints.get(0));
            startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            startMarker.setTitle("Start");
            mapView.getOverlays().add(startMarker);
            if (routePoints.size() > 1) {
                finishMarker = new Marker(mapView);
                finishMarker.setPosition(routePoints.get(routePoints.size() - 1));
                finishMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                finishMarker.setTitle("Finish");
                mapView.getOverlays().add(finishMarker);
            }
        } catch (Exception ignored) {
        }
    }

    private void setupListeners() {
        btnStartPause.setOnClickListener(v -> {
            if (!isTracking) {
                startTracking();
            } else if (!isPaused) {
                pauseTracking(false);
            } else {
                resumeTracking();
            }
        });

        btnFinish.setOnClickListener(v -> showSaveDialog());
        btnLock.setOnClickListener(v -> setLocked(true));
        btnUnlock.setOnClickListener(v -> setLocked(false));
        btnPhoto.setOnClickListener(v -> capturePhoto());
        btnSettings.setOnClickListener(v -> showSettingsDialog());
        btnUpdate.setOnClickListener(v -> {
            Toast.makeText(this, "Memeriksa update…", Toast.LENGTH_SHORT).show();
            new UpdateChecker(this).checkAndShowDialog(this);
        });

        btnTabRecord.setOnClickListener(v -> {
            layoutRecord.setVisibility(View.VISIBLE);
            layoutFeed.setVisibility(View.GONE);
            btnTabRecord.setTextColor(Color.parseColor("#A3E635"));
            btnTabFeed.setTextColor(Color.parseColor("#94A3B8"));
            // v2.1.0: pindah tab dengan fade + naik halus, bukan muncul tiba-tiba.
            UiAnimations.fadeSlideIn(layoutRecord, 0);
        });

        btnTabFeed.setOnClickListener(v -> {
            layoutRecord.setVisibility(View.GONE);
            layoutFeed.setVisibility(View.VISIBLE);
            btnTabFeed.setTextColor(Color.parseColor("#A3E635"));
            btnTabRecord.setTextColor(Color.parseColor("#94A3B8"));
            UiAnimations.fadeSlideIn(layoutFeed, 0);
            updateWeeklyGoalUI();
        });

        // v2.1.0: ganti mode olahraga memberi denyut kecil pada kartu Rekam.
        if (rgSportType != null) {
            rgSportType.setOnCheckedChangeListener((group, checkedId) ->
                    UiAnimations.pulse(findViewById(R.id.cardScroll)));
        }

        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int st, int c, int a) {
                }

                @Override
                public void onTextChanged(CharSequence s, int st, int b, int c) {
                    if (adapter != null) adapter.setQuery(s.toString());
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }
        if (rgFilter != null) {
            rgFilter.setOnCheckedChangeListener((group, checkedId) -> {
                if (adapter == null) return;
                if (checkedId == R.id.rbFilterRun) adapter.setSportFilter("Lari");
                else if (checkedId == R.id.rbFilterRide) adapter.setSportFilter("Gowes");
                else if (checkedId == R.id.rbFilterWalk) adapter.setSportFilter("Jalan");
                else adapter.setSportFilter("");
            });
        }
    }

    private void setLocked(boolean locked) {
        if (layoutLock != null) layoutLock.setVisibility(locked ? View.VISIBLE : View.GONE);
        if (locked) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            Toast.makeText(this, "Layar dikunci — ketuk Buka Kunci untuk kontrol.", Toast.LENGTH_SHORT).show();
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void startTracking() {
        isTracking = true;
        isPaused = false;
        autoPaused = false;
        segmentStartRealtimeMs = SystemClock.elapsedRealtime();
        splitStartElapsedSec = 0L;
        lastSplitKm = 0.0;
        announcedKm = 0;
        lastMoveMs = System.currentTimeMillis();
        setStartButtonState("JEDA", "#F59E0B");
        btnFinish.setVisibility(View.VISIBLE);
        timerHandler.post(timerRunnable);
        UpdateNotificationHelper.showTrackingNotification(this, "Merekam… 0.00 km");
        voice.announce("Mulai merekam.");
    }

    private void pauseTracking(boolean auto) {
        if (segmentStartRealtimeMs > 0L) {
            accumulatedElapsedMs += Math.max(0L, SystemClock.elapsedRealtime() - segmentStartRealtimeMs);
            segmentStartRealtimeMs = 0L;
        }
        isPaused = true;
        autoPaused = auto;
        updateLiveStatsUI();
        setStartButtonState("LANJUT", "#22C55E");
        timerHandler.removeCallbacks(timerRunnable);
        if (auto) Toast.makeText(this, "Auto-pause: kamu berhenti bergerak.", Toast.LENGTH_SHORT).show();
    }

    private void resumeTracking() {
        isPaused = false;
        autoPaused = false;
        segmentStartRealtimeMs = SystemClock.elapsedRealtime();
        lastMoveMs = System.currentTimeMillis();
        setStartButtonState("JEDA", "#F59E0B");
        timerHandler.post(timerRunnable);
    }

    private void checkAutoPause() {
        if (!settings.autoPause() || !isTracking || isPaused) return;
        if (System.currentTimeMillis() - lastMoveMs > AUTO_PAUSE_AFTER_MS) {
            pauseTracking(true);
        }
    }

    private void capturePhoto() {
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "TAPAK_" + System.currentTimeMillis() + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TAPAK");
            }
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                Toast.makeText(this, "Tidak bisa membuka kamera.", Toast.LENGTH_SHORT).show();
                return;
            }
            pendingPhotoCaptureUri = uri;
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            photoLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Kamera gagal: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_LOCATION);
        } else {
            startLocationUpdates();
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATION);
        }
    }

    private void startLocationUpdates() {
        if (locationManager == null) {
            locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        }
        if (locationManager == null) return;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return;
        // Periksa GPS aktif; bila mati, beri tahu pengguna (bug lama: diam saja).
        boolean gpsOn = false;
        try {
            gpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Exception ignored) {
        }
        if (!gpsOn) {
            tvGpsStatus.setText("GPS: Mati");
            Toast.makeText(this, "GPS mati. Aktifkan GPS agar pelacakan akurat.", Toast.LENGTH_LONG).show();
        }
        // Realtime: 1 dtk / 2 m saat aktif; hemat baterai: 5 dtk / 10 m.
        long minTime = settings.batterySaver() ? 5000L : 1000L;
        float minDist = settings.batterySaver() ? 10f : 2f;
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, minTime, minDist, this);
            locationUpdatesActive = true;
        } catch (Exception e) {
            tvGpsStatus.setText("GPS: Tidak tersedia");
        }
        try {
            // Fallback jaringan bila GPS belum dapat sinyal (dalam ruangan).
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, minTime, minDist, this);
        } catch (Exception ignored) {
        }
    }

    private void stopLocationUpdates() {
        if (locationManager != null && locationUpdatesActive) {
            try {
                locationManager.removeUpdates(this);
            } catch (Exception ignored) {
            }
            locationUpdatesActive = false;
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        if (location == null) return;
        // Filter akurasi: titik dengan akurasi buruk (>50 m) merusak jarak.
        if (location.hasAccuracy() && location.getAccuracy() > MIN_ACCURACY_M) {
            tvGpsStatus.setText("GPS: Lemah (" + (int) location.getAccuracy() + "m)");
            return;
        }
        String provider = location.getProvider() != null ? location.getProvider() : "";
        tvGpsStatus.setText("GPS: Siap (" + (int) location.getAccuracy() + "m"
                + ("gps".equals(provider) ? "" : " • " + provider) + ")");
        GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());

        if (isTracking && !isPaused) {
            if (lastLocation != null) {
                float dist = lastLocation.distanceTo(location);
                double speedKmh = location.hasSpeed() ? location.getSpeed() * 3.6 : 0;
                if (dist > 1.5f) {
                    totalDistanceMeters += dist;
                    if (location.hasAltitude() && lastLocation.hasAltitude()) {
                        double gain = location.getAltitude() - lastLocation.getAltitude();
                        if (gain > 0) elevationGainM += gain;
                    }
                    GeoPoint prev = routePoints.isEmpty() ? point : routePoints.get(routePoints.size() - 1);
                    routePoints.add(point);
                    addRouteSegment(prev, point, speedKmh);
                    placeStartFinishMarkers();
                    mapView.invalidate();
                    lastMoveMs = System.currentTimeMillis();
                    if (autoPaused) resumeTracking();
                    checkSplit();
                }
            } else {
                routePoints.add(point);
                placeStartFinishMarkers();
            }
            lastLocation = location;
            updateLiveStatsUI();
        }
        // BUG LAMA: animateTo di setiap titik membuat peta meloncat terus.
        // Sekarang hanya ikuti bila sedang merekam dan titik baru cukup jauh.
        if (isTracking && !isPaused && lastLocation != null) {
            mapView.getController().animateTo(point);
        }
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        tvGpsStatus.setText("GPS: Mati");
        Toast.makeText(this, "Penyedia lokasi " + provider + " dimatikan.", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        tvGpsStatus.setText("GPS: Mencari sinyal…");
        startLocationUpdates();
    }

    private void checkSplit() {
        double km = totalDistanceMeters / 1000.0;
        int wholeKm = (int) km;
        if (wholeKm > announcedKm) {
            long elapsed = getCurrentElapsedSeconds();
            splitsSeconds.add((double) (elapsed - splitStartElapsedSec));
            splitStartElapsedSec = elapsed;
            lastSplitKm = km;
            announcedKm = wholeKm;
            voice.announceKm(wholeKm, StatsCalculator.formatDuration(elapsed),
                    StatsCalculator.formatPace(elapsed, km));
            Toast.makeText(this, "Km " + wholeKm + " selesai!", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateLiveStatsUI() {
        long elapsedSeconds = getCurrentElapsedSeconds();
        tvDuration.setText(StatsCalculator.formatDuration(elapsedSeconds));

        double distKm = totalDistanceMeters / 1000.0;
        double displayDist = settings.isImperial() ? settings.toDisplayDistance(distKm) : distKm;
        animateDistanceTo(displayDist);
        String pace = StatsCalculator.formatPace(elapsedSeconds, distKm);
        tvPace.setText(pace);

        int calories = StatsCalculator.calculateCalories(getSelectedSportName(), distKm,
                elapsedSeconds, settings.weightKg());
        tvCalories.setText(String.valueOf(calories));

        double speed = StatsCalculator.avgSpeedKmh(distKm, elapsedSeconds);
        tvSpeed.setText(String.format(Locale.US, "%.1f %s/jam",
                settings.isImperial() ? speed * 0.621371 : speed,
                settings.isImperial() ? "mi" : "km"));

        long eta = StatsCalculator.estimateFinishSeconds(settings.dailyGoalKm(), distKm, elapsedSeconds);
        tvEta.setText(eta < 0 ? "ETA target: -" : "ETA target: " + StatsCalculator.formatDuration(eta));

        if (!splitsSeconds.isEmpty()) {
            double lastSplit = splitsSeconds.get(splitsSeconds.size() - 1);
            tvSplit.setText("Split terakhir: " + StatsCalculator.formatDuration(Math.round(lastSplit)) + " /km");
        } else {
            tvSplit.setText("Split: - (selesai tiap 1 km)");
        }
        if (isTracking) {
            UpdateNotificationHelper.showTrackingNotification(this,
                    String.format(Locale.US, "%.2f %s • %s • Pace %s",
                            displayDist, settings.distanceUnit(),
                            StatsCalculator.formatDuration(elapsedSeconds), pace));
        }
    }

    /** v2.1.0: animasi masuk bertahap + efek tekan pada tombol utama. */
    private void playEntranceAnimations() {
        UiAnimations.fadeSlideDown(findViewById(R.id.headerLayout), 0);
        UiAnimations.fadeSlideIn(findViewById(R.id.cardTime), 100);
        UiAnimations.fadeSlideIn(findViewById(R.id.cardDistance), 180);
        UiAnimations.fadeSlideIn(findViewById(R.id.statRow2), 260);
        UiAnimations.fadeSlideIn(btnStartPause, 340);
        UiAnimations.pressScale(btnStartPause);
        UiAnimations.pressScale(btnFinish);
        UiAnimations.pressScale(btnTabRecord);
        UiAnimations.pressScale(btnTabFeed);
    }

    /** v2.1.0: teks + warna tombol MULAI/JEDA/LANJUT berubah dengan transisi halus. */
    private void setStartButtonState(String text, String colorHex) {
        if (btnStartPause == null) return;
        btnStartPause.setText(text);
        UiAnimations.animateButtonTint(btnStartPause, colorHex);
    }

    /** v2.1.0: angka jarak berubah mulus (hitung naik), bukan lompat tiap detik. */
    private void animateDistanceTo(double targetKm) {
        if (tvDistance == null) return;
        if (lastShownDistKm < 0) {
            lastShownDistKm = targetKm;
            tvDistance.setText(String.format(Locale.US, "%.2f", targetKm));
            return;
        }
        if (Math.abs(targetKm - lastShownDistKm) < 0.0005) return;
        if (distanceAnimator != null) distanceAnimator.cancel();
        final double from = lastShownDistKm;
        distanceAnimator = ValueAnimator.ofFloat((float) from, (float) targetKm);
        distanceAnimator.setDuration(350);
        distanceAnimator.addUpdateListener(a -> {
            if (tvDistance != null) {
                tvDistance.setText(String.format(Locale.US, "%.2f",
                        (double) (Float) a.getAnimatedValue()));
            }
        });
        distanceAnimator.start();
        lastShownDistKm = targetKm;
    }

    private int calculateCalories(double distKm) {
        return StatsCalculator.calculateCalories(getSelectedSportName(), distKm,
                getCurrentElapsedSeconds(), settings.weightKg());
    }

    private String getSelectedSportName() {
        int checkedId = rgSportType.getCheckedRadioButtonId();
        if (checkedId == R.id.rbRide) return "Gowes";
        if (checkedId == R.id.rbWalk) return "Jalan";
        return "Lari";
    }

    private void showSaveDialog() {
        // BUG LAMA: membatalkan dialog ("Lanjut Rekam") tidak memulihkan
        // segmentStart -> waktu berhenti. Sekarang: pause dulu dengan benar,
        // dan "Lanjut" memulihkan segment.
        pauseTracking(false);
        isTracking = false; // sementara; "Lanjut" mengembalikannya ke true

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(48, 24, 48, 8);
        EditText inputTitle = new EditText(this);
        inputTitle.setHint("Contoh: Lari Pagi Alun-Alun");
        EditText inputNote = new EditText(this);
        inputNote.setHint("Catatan (opsional): rute, cuaca, perasaan…");
        form.addView(inputTitle);
        form.addView(inputNote);

        new AlertDialog.Builder(this)
                .setTitle("Simpan Aktivitas")
                .setMessage("Beri judul aktivitas kerenmu:")
                .setView(form)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String title = inputTitle.getText().toString().trim();
                    if (title.isEmpty()) title = getSelectedSportName() + " Santai";
                    String note = inputNote.getText().toString().trim();
                    saveCurrentActivity(title, note);
                })
                .setNegativeButton("Lanjut Rekam", (dialog, which) -> {
                    isTracking = true;
                    resumeTracking();
                })
                .setNeutralButton("Buang", (dialog, which) -> resetTracker())
                .show();
    }

    private void saveCurrentActivity(String title, String note) {
        double distKm = totalDistanceMeters / 1000.0;
        long nowMs = System.currentTimeMillis();
        String dateStr = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(new Date(nowMs));
        List<ActivityModel.RoutePoint> savedPoints = new ArrayList<>();
        for (GeoPoint gp : routePoints) {
            savedPoints.add(new ActivityModel.RoutePoint(gp.getLatitude(), gp.getLongitude()));
        }
        long elapsed = getCurrentElapsedSeconds();
        ActivityModel newAct = new ActivityModel(
                String.valueOf(nowMs), title, getSelectedSportName(), dateStr, nowMs,
                distKm, StatsCalculator.formatDuration(elapsed),
                StatsCalculator.formatPace(elapsed, distKm), calculateCalories(distKm), savedPoints);
        newAct.note = note;
        newAct.photoUri = pendingPhotoUri;
        newAct.splitsSeconds = new ArrayList<>(splitsSeconds);
        newAct.elevationGainM = elevationGainM;
        newAct.avgSpeedKmh = StatsCalculator.avgSpeedKmh(distKm, elapsed);

        activityList.add(0, newAct);
        store.save(activityList);
        if (adapter != null) adapter.refresh();
        // Pencapaian + perbandingan dengan aktivitas sebelumnya.
        List<Achievements.Badge> fresh = achievements.checkNew(newAct, activityList);
        String compare = StatsCalculator.compareWithPrevious(newAct, activityList);
        resetTracker();
        btnTabFeed.performClick();
        TapakWidget.updateAll(this);
        String msg = "Aktivitas tersimpan di Linimasa!\n" + compare;
        if (!fresh.isEmpty()) {
            msg += "\n🏅 Badge baru: " + fresh.get(0).title;
            for (int i = 1; i < fresh.size(); i++) msg += ", " + fresh.get(i).title;
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        UpdateNotificationHelper.cancelTrackingNotification(this);
    }

    private void showDownloadFormatDialog(ActivityModel item) {
        if (item == null) return;
        String[] options = {
                "Kartu Peta PNG (Dengan Background)",
                "Kartu Peta PNG (No Background / Transparan)",
                "Jalur Rute GPX (File Koordinat)",
                "Data CSV (Spreadsheet)"
        };
        new AlertDialog.Builder(this)
                .setTitle("Unduh Hasil Aktivitas")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) exportActivityAsPng(item, true);
                    else if (which == 1) exportActivityAsPng(item, false);
                    else if (which == 2) exportActivityAsGpx(item);
                    else exportActivityAsCsv(item);
                })
                .show();
    }

    private void exportActivityAsPng(ActivityModel item, boolean withBackground) {
        int width = 1080;
        int height = 1350;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(withBackground ? Color.parseColor("#050807") : Color.TRANSPARENT);

        Paint brandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        brandPaint.setColor(Color.parseColor("#A3E635"));
        brandPaint.setTextSize(54f);
        brandPaint.setFakeBoldText(true);
        canvas.drawText("TAPAK.", 72f, 120f, brandPaint);

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(46f);
        titlePaint.setFakeBoldText(true);
        String title = item.title != null ? item.title : "";
        // Potong judul agar tidak keluar dari kartu (bug lama: teks meluber).
        if (titlePaint.measureText(title) > width - 144) {
            title = titlePaint.breakText(title, true, width - 144, null) > 0
                    ? title.substring(0, titlePaint.breakText(title, true, width - 144, null)) + "…" : title;
        }
        canvas.drawText(title, 72f, 195f, titlePaint);

        Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(Color.parseColor("#B0B7C3"));
        subPaint.setTextSize(30f);
        canvas.drawText(item.sportType + " • " + item.date, 72f, 245f, subPaint);

        float mapLeft = 72f, mapTop = 290f, mapRight = width - 72f, mapBottom = 910f;
        if (withBackground) {
            Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            boxPaint.setColor(Color.parseColor("#101613"));
            canvas.drawRoundRect(mapLeft, mapTop, mapRight, mapBottom, 32f, 32f, boxPaint);
        }
        if (item.safeRoutePoints().size() >= 2) {
            double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
            double minLon = Double.MAX_VALUE, maxLon = -Double.MAX_VALUE;
            for (ActivityModel.RoutePoint p : item.safeRoutePoints()) {
                minLat = Math.min(minLat, p.lat);
                maxLat = Math.max(maxLat, p.lat);
                minLon = Math.min(minLon, p.lon);
                maxLon = Math.max(maxLon, p.lon);
            }
            double spanLat = Math.max(maxLat - minLat, 0.0005);
            double spanLon = Math.max(maxLon - minLon, 0.0005);
            Path path = new Path();
            float pad = 80f;
            float drawW = (mapRight - mapLeft) - (pad * 2);
            float drawH = (mapBottom - mapTop) - (pad * 2);
            for (int i = 0; i < item.safeRoutePoints().size(); i++) {
                ActivityModel.RoutePoint p = item.safeRoutePoints().get(i);
                float x = mapLeft + pad + (float) ((p.lon - minLon) / spanLon) * drawW;
                float y = mapTop + pad + (float) (1.0 - ((p.lat - minLat) / spanLat)) * drawH;
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            routePaint.setColor(Color.parseColor("#A3E635"));
            routePaint.setStyle(Paint.Style.STROKE);
            routePaint.setStrokeWidth(12f);
            routePaint.setStrokeCap(Paint.Cap.ROUND);
            routePaint.setStrokeJoin(Paint.Join.ROUND);
            canvas.drawPath(path, routePaint);
        } else {
            Paint noRoutePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            noRoutePaint.setColor(Color.parseColor("#8A93A2"));
            noRoutePaint.setTextSize(32f);
            noRoutePaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Jejak rute tersimpan untuk sesi ini", (mapLeft + mapRight) / 2f, (mapTop + mapBottom) / 2f, noRoutePaint);
        }
        Paint statLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
        statLabel.setColor(Color.parseColor("#9AA2B1"));
        statLabel.setTextSize(28f);
        Paint statVal = new Paint(Paint.ANTI_ALIAS_FLAG);
        statVal.setColor(Color.WHITE);
        statVal.setTextSize(42f);
        statVal.setFakeBoldText(true);
        canvas.drawText("JARAK", 72f, 1000f, statLabel);
        canvas.drawText(String.format(Locale.US, "%.2f km", item.distanceKm), 72f, 1055f, statVal);
        canvas.drawText("PACE", 420f, 1000f, statLabel);
        canvas.drawText(item.paceStr, 420f, 1055f, statVal);
        canvas.drawText("WAKTU", 760f, 1000f, statLabel);
        canvas.drawText(item.durationStr, 760f, 1055f, statVal);
        canvas.drawText("ELEVASI +" + String.format(Locale.US, "%.0f m", item.elevationGainM), 72f, 1130f, statLabel);

        String suffix = withBackground ? "_BG" : "_NOBG";
        String fileName = "TAPAK_" + item.id + suffix + ".png";
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TAPAK");
                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out != null) bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                    Toast.makeText(this, "PNG tersimpan di Galeri (Pictures/TAPAK/" + fileName + ")", Toast.LENGTH_LONG).show();
                }
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "TAPAK");
                if (!dir.exists()) dir.mkdirs();
                File file = new File(dir, fileName);
                try (FileOutputStream out = new FileOutputStream(file)) {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
                Toast.makeText(this, "PNG tersimpan di " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Gagal menyimpan PNG: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            bitmap.recycle();
        }
    }

    private void exportActivityAsGpx(ActivityModel item) {
        // BUG LAMA: tulis ke Downloads via API deprecated + judul tak di-escape.
        // Sekarang: GpxUtil (escape XML) + folder privat + bagikan via FileProvider.
        try {
            File dir = new File(getExternalFilesDir(null), "TAPAK");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "TAPAK_" + item.id + ".gpx");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(GpxUtil.exportGpx(item).getBytes("UTF-8"));
            }
            Toast.makeText(this, "GPX tersimpan: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
            ShareHelper.shareFile(this, file, "application/gpx+xml", "Bagikan GPX");
        } catch (Exception e) {
            Toast.makeText(this, "Gagal menyimpan GPX: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void exportActivityAsCsv(ActivityModel item) {
        try {
            List<ActivityModel> one = new ArrayList<>();
            one.add(item);
            File dir = new File(getExternalFilesDir(null), "TAPAK");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "TAPAK_" + item.id + ".csv");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(GpxUtil.exportCsv(one).getBytes("UTF-8"));
            }
            ShareHelper.shareFile(this, file, "text/csv", "Bagikan CSV");
        } catch (Exception e) {
            Toast.makeText(this, "Gagal menyimpan CSV: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void importGpxFromUri(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            List<ActivityModel.RoutePoint> points = GpxUtil.importGpx(in);
            if (points.size() < 2) {
                Toast.makeText(this, "GPX tidak berisi rute yang valid.", Toast.LENGTH_LONG).show();
                return;
            }
            double km = GpxUtil.distanceKm(points);
            long nowMs = System.currentTimeMillis();
            String dateStr = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(new Date(nowMs));
            ActivityModel act = new ActivityModel(String.valueOf(nowMs), "Impor GPX",
                    getSelectedSportName(), dateStr, nowMs, km, "00:00:00", "0'00\"",
                    StatsCalculator.calculateCalories(getSelectedSportName(), km, 0, settings.weightKg()), points);
            activityList.add(0, act);
            store.save(activityList);
            if (adapter != null) adapter.refresh();
            updateWeeklyGoalUI();
            Toast.makeText(this, "GPX diimpor: " + String.format(Locale.US, "%.2f km, %d titik", km, points.size()), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal impor GPX: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void restoreFromUri(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) return;
            byte[] bytes = new byte[in.available()];
            int read = in.read(bytes);
            if (read <= 0) return;
            File tmp = new File(getCacheDir(), "restore.json");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(bytes, 0, read);
            }
            List<ActivityModel> restored = store.readBackupFile(tmp);
            if (restored.isEmpty()) {
                Toast.makeText(this, "File backup kosong / rusak.", Toast.LENGTH_LONG).show();
                return;
            }
            activityList = restored;
            store.save(activityList);
            if (adapter != null) adapter.refresh();
            updateWeeklyGoalUI();
            Toast.makeText(this, "Riwayat dipulihkan: " + restored.size() + " aktivitas.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal restore: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showSettingsDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null);
        CheckBox cbVoice = view.findViewById(R.id.cbVoice);
        CheckBox cbAutoPause = view.findViewById(R.id.cbAutoPause);
        CheckBox cbBattery = view.findViewById(R.id.cbBattery);
        CheckBox cbNightMap = view.findViewById(R.id.cbNightMap);
        CheckBox cbReminder = view.findViewById(R.id.cbReminder);
        CheckBox cbImperial = view.findViewById(R.id.cbImperial);
        EditText etWeight = view.findViewById(R.id.etWeight);
        EditText etDailyGoal = view.findViewById(R.id.etDailyGoal);
        EditText etMonthlyGoal = view.findViewById(R.id.etMonthlyGoal);
        Button btnBackup = view.findViewById(R.id.btnBackup);
        Button btnRestore = view.findViewById(R.id.btnRestore);
        Button btnImportGpx = view.findViewById(R.id.btnImportGpx);
        Button btnExportCsv = view.findViewById(R.id.btnExportCsv);
        Button btnLogout = view.findViewById(R.id.btnLogout);

        cbVoice.setChecked(settings.voiceFeedback());
        cbAutoPause.setChecked(settings.autoPause());
        cbBattery.setChecked(settings.batterySaver());
        cbNightMap.setChecked(settings.nightMap());
        cbReminder.setChecked(settings.reminderEnabled());
        cbImperial.setChecked(settings.isImperial());
        etWeight.setText(String.valueOf((int) settings.weightKg()));
        etDailyGoal.setText(String.valueOf(settings.dailyGoalKm()));
        etMonthlyGoal.setText(String.valueOf(settings.monthlyGoalKm()));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Pengaturan TAPAK")
                .setView(view)
                .setPositiveButton("Simpan", (d, w) -> {
                    settings.setVoiceFeedback(cbVoice.isChecked());
                    settings.setAutoPause(cbAutoPause.isChecked());
                    settings.setBatterySaver(cbBattery.isChecked());
                    settings.setNightMap(cbNightMap.isChecked());
                    settings.setReminderEnabled(cbReminder.isChecked());
                    settings.setImperial(cbImperial.isChecked());
                    voice.setEnabled(cbVoice.isChecked());
                    try {
                        settings.setWeightKg(Float.parseFloat(etWeight.getText().toString()));
                        settings.setDailyGoalKm(Double.parseDouble(etDailyGoal.getText().toString()));
                        settings.setMonthlyGoalKm(Double.parseDouble(etMonthlyGoal.getText().toString()));
                    } catch (Exception ignored) {
                    }
                    if (cbReminder.isChecked()) ReminderWorker.schedule(this);
                    else ReminderWorker.cancel(this);
                    applyNightMap();
                    updateWeeklyGoalUI();
                    Toast.makeText(this, "Pengaturan disimpan.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Tutup", null)
                .create();
        btnBackup.setOnClickListener(v -> {
            try {
                File f = store.writeBackupFile(this, activityList);
                ShareHelper.shareFile(this, f, "application/json", "Bagikan backup TAPAK");
            } catch (Exception e) {
                Toast.makeText(this, "Backup gagal: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        btnRestore.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            restoreLauncher.launch(i);
            dialog.dismiss();
        });
        btnImportGpx.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            importGpxLauncher.launch(i);
            dialog.dismiss();
        });
        btnExportCsv.setOnClickListener(v -> {
            try {
                File dir = new File(getExternalFilesDir(null), "TAPAK");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, "tapak-semua.csv");
                try (FileOutputStream out = new FileOutputStream(f)) {
                    out.write(GpxUtil.exportCsv(activityList).getBytes("UTF-8"));
                }
                ShareHelper.shareFile(this, f, "text/csv", "Bagikan CSV");
            } catch (Exception e) {
                Toast.makeText(this, "Ekspor CSV gagal: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        btnLogout.setOnClickListener(v -> {
            dialog.dismiss();
            logoutToLogin();
        });
        dialog.show();
    }

    private void resetTracker() {
        isTracking = false;
        isPaused = false;
        autoPaused = false;
        accumulatedElapsedMs = 0L;
        segmentStartRealtimeMs = 0L;
        totalDistanceMeters = 0.0;
        elevationGainM = 0.0;
        lastLocation = null;
        routePoints.clear();
        splitsSeconds.clear();
        announcedKm = 0;
        pendingPhotoUri = "";
        for (Polyline seg : routeSegments) mapView.getOverlays().remove(seg);
        routeSegments.clear();
        if (startMarker != null) mapView.getOverlays().remove(startMarker);
        if (finishMarker != null) mapView.getOverlays().remove(finishMarker);
        startMarker = null;
        finishMarker = null;
        mapView.invalidate();
        timerHandler.removeCallbacks(timerRunnable);
        UpdateNotificationHelper.cancelTrackingNotification(this);

        tvDuration.setText("00:00:00");
        tvDistance.setText("0.00");
        tvPace.setText("0'00\"");
        tvCalories.setText("0");
        tvSpeed.setText("0.0 km/jam");
        tvEta.setText("ETA target: -");
        tvSplit.setText("Split: - (selesai tiap 1 km)");
        setStartButtonState("MULAI", "#22C55E");
        lastShownDistKm = -1;
        btnFinish.setVisibility(View.GONE);
    }

    private void loadActivities() {
        // ActivityStore: tidak pernah null, data rusak dicadangkan.
        activityList = store.load();
        adapter = new ActivityAdapter(activityList, new ActivityAdapter.OnActivityActionListener() {
            @Override
            public void onKudosClick(int position) {
                ActivityModel item = adapter.getShownItem(position);
                if (item == null) return;
                item.kudosCount++;
                store.save(activityList);
                adapter.notifyItemChanged(position);
            }

            @Override
            public void onDownloadClick(int position) {
                ActivityModel item = adapter.getShownItem(position);
                showDownloadFormatDialog(item);
            }

            @Override
            public void onDeleteClick(int position) {
                ActivityModel item = adapter.getShownItem(position);
                if (item == null) return;
                activityList.remove(item);
                store.save(activityList);
                adapter.refresh();
                updateWeeklyGoalUI();
                TapakWidget.updateAll(MainActivity.this);
            }

            @Override
            public void onShareClick(int position) {
                ActivityModel item = adapter.getShownItem(position);
                ShareHelper.shareText(MainActivity.this, item);
            }

            @Override
            public void onItemClick(int position) {
                ActivityModel item = adapter.getShownItem(position);
                if (item == null) return;
                String detail = item.title + "\n" + item.sportType + " • " + item.date
                        + "\nJarak " + String.format(Locale.US, "%.2f km", item.distanceKm)
                        + " • Pace " + item.paceStr + " • " + item.calories + " kkal"
                        + "\nElevasi +" + String.format(Locale.US, "%.0f m", item.elevationGainM)
                        + " • Kecepatan rata-rata " + String.format(Locale.US, "%.1f km/jam", item.avgSpeedKmh)
                        + (item.safeNote().isEmpty() ? "" : "\nCatatan: " + item.safeNote())
                        + "\n\n" + StatsCalculator.compareWithPrevious(item, activityList);
                LinearLayout detailView = new LinearLayout(MainActivity.this);
                detailView.setOrientation(LinearLayout.VERTICAL);
                detailView.setPadding(32, 16, 32, 8);
                PaceChartView chart = new PaceChartView(MainActivity.this);
                chart.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 320));
                chart.setData(item.safeSplits(), item.safeRoutePoints());
                detailView.addView(chart);
                TextView tvDetail = new TextView(MainActivity.this);
                tvDetail.setText(detail);
                tvDetail.setTextColor(Color.parseColor("#F1F5F9"));
                detailView.addView(tvDetail);
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Detail Aktivitas")
                        .setView(detailView)
                        .setPositiveButton("Bagikan", (d, w) -> ShareHelper.shareText(MainActivity.this, item))
                        .setNegativeButton("Tutup", null)
                        .show();
            }
        });
        rvFeed.setLayoutManager(new LinearLayoutManager(this));
        rvFeed.setAdapter(adapter);
        updateWeeklyGoalUI();
    }

    private void updateWeeklyGoalUI() {
        double totalKm = StatsCalculator.weeklyTotalKm(activityList);
        tvWeeklyTotal.setText(String.format(Locale.US, "%.2f km / %.1f km", totalKm, WEEKLY_GOAL_KM));
        int progress = (int) ((totalKm / WEEKLY_GOAL_KM) * 100);
        pbWeeklyGoal.setProgress(Math.min(progress, 100));

        int streak = StatsCalculator.dailyStreak(activityList);
        tvWeeklyStreak.setText("🔥 Streak harian: " + streak + (streak == 1 ? " hari" : " hari"));

        double monthKm = StatsCalculator.monthlyTotalKm(activityList);
        tvMonthlyTotal.setText(String.format(Locale.US,
                "Bulan ini: %.2f / %.0f km", monthKm, settings.monthlyGoalKm()));
        double todayKm = StatsCalculator.todayTotalKm(activityList);
        tvDailyGoal.setText(String.format(Locale.US,
                "Hari ini: %.2f / %.1f km", todayKm, settings.dailyGoalKm()));
        List<Achievements.Badge> earned = achievements.earned();
        tvBadges.setText(earned.isEmpty() ? "🏅 Badge: belum ada — selesaikan aktivitas pertamamu!"
                : "🏅 Badge (" + earned.size() + "): " + earned.get(0).title
                + (earned.size() > 1 ? " + " + (earned.size() - 1) + " lainnya" : ""));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        } else if (requestCode == REQ_LOCATION) {
            tvGpsStatus.setText("GPS: Izin ditolak");
            Toast.makeText(this, "Izin lokasi diperlukan untuk merekam rute.", Toast.LENGTH_LONG).show();
        }
        // REQ_NOTIFICATION: penolakan tidak fatal — update tetap dicek, hanya
        // notifikasi yang tidak muncul.
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
        if (myLocationOverlay != null) myLocationOverlay.enableMyLocation();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
        // BUG LAMA: overlay lokasi tidak pernah dimatikan. Bila tidak sedang
        // merekam, hentikan update lokasi di onPause (hemat baterai).
        if (!isTracking) {
            stopLocationUpdates();
            if (myLocationOverlay != null) myLocationOverlay.disableMyLocation();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // BUG LAMA: tidak ada onDestroy sama sekali — Handler, listener GPS,
        // overlay peta, dan TTS bocor setelah Activity dihancurkan.
        timerHandler.removeCallbacks(timerRunnable);
        stopLocationUpdates();
        if (myLocationOverlay != null) {
            try {
                myLocationOverlay.disableMyLocation();
                myLocationOverlay.disableFollowLocation();
            } catch (Exception ignored) {
            }
        }
        // PERBAIKAN BUILD 2026-12-05: OSMDroid MapView TIDAK punya method
        // onDestroy (error "cannot find symbol" di GitHub Actions).
        // API cleanup yang benar adalah onDetach() — melepaskan tile provider
        // dan overlay. onPause() sudah dipanggil lebih dulu di onPause().
        if (mapView != null) mapView.onDetach();
        if (voice != null) voice.shutdown();
        UpdateNotificationHelper.cancelTrackingNotification(this);
    }
}
