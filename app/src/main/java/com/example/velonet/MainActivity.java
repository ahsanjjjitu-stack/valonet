package com.example.velonet;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.velonet.download_upload_pack.DownloadTester;
import com.example.velonet.download_upload_pack.UploadTester;
import com.example.velonet.history_pack.HistoryAdapter;
import com.example.velonet.history_pack.HistoryManager;
import com.example.velonet.history_pack.TestHistoryItem;
import com.example.velonet.others_pack.AppPreferences;
import com.example.velonet.others_pack.CustomToast;
import com.example.velonet.others_pack.NetworkHelper;
import com.example.velonet.others_pack.SettingsBottomSheet;
import com.example.velonet.ping_jitter_pack.PingResult;
import com.example.velonet.ping_jitter_pack.PingTester;
import com.example.velonet.servers_pack.ServerRepository;

import com.example.velonet.servers_pack.ServerSelector;
import com.example.velonet.servers_pack.SpeedFormatter;
import com.example.velonet.servers_pack.SpeedServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // --------------------------------------- nav and animation variable ----------------------------------------
    private View[] screens;
    private FrameLayout[] pills;
    private ImageView[] icons;
    private TextView[] labels;
    private final List<Animator> ringAnimators = new ArrayList<>();






    // --------------------------------------------- home layout all variable ------------------------------------------
    private View btnStart;
    private ImageView homePlayCancelIc;
    private TextView tvHomeStartLabel;
    private TextView tvLastDate;
    private TextView tvLastDownload;
    private TextView tvLastDownloadUnit;
    private TextView tvLastUpload;
    private TextView tvLastUploadUnit;







    // ---------------------------------------------- internet test all variable ----------------------------------------
    private ImageButton btnCloseTest;
    private ProgressBar gaugeArc;
    private TextView tvGaugeValue, tvGaugeUnit;
    private View viewPhaseDot;
    private TextView tvPhase;

    private ImageView ivTickPing, ivTickDownload, ivTickUpload;
    private ProgressBar pbPing, pbDownload, pbUpload;

    private TextView tvDownload, tvDownloadUnit;
    private TextView tvUpload, tvUploadUnit;
    private TextView tvPing, tvJitter, tvLoss;

    private LinearLayout btnPrimary;
    private ImageView ivPrimaryIcon;
    private TextView tvPrimaryLabel;
    private TextView btnCancel;

    private AppPreferences prefs;
    private HistoryManager historyManager;
    private List<SpeedServer> servers;
    private SpeedServer activeServer;

    private PingTester pingTester;
    private DownloadTester downloadTester;
    private UploadTester uploadTester;

    private boolean isTestRunning = false;
    private boolean isCancelledByUser = false;

    private String currentUnit = AppPreferences.UNIT_MBPS;
    private String currentNetworkType = "Unknown";

    private double finalPingMs = 0.0;
    private double finalJitterMs = 0.0;
    private double finalLossPct = 0.0;
    private double finalDownloadMbps = 0.0;
    private double finalUploadMbps = 0.0;

    // Class fields-এ যুক্ত কর:
    private final java.util.LinkedList<SpeedServer> serverQueue = new java.util.LinkedList<>();








    // --------------------------------------------- history layout all variable ------------------------------------------
    private TextView tvHistoryCount;
    private LinearLayout btnClearAll;
    private LinearLayout layoutConfirmClear;
    private TextView btnClearCancel;
    private TextView btnClearConfirm;

    private RecyclerView rvHistory;
    private LinearLayout layoutHistoryEmpty;
    private HistoryAdapter adapter;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);



        // --------------------------------------- nav and animation all code ----------------------------------------

        screens = new View[]{
                findViewById(R.id.layoutHome),
                findViewById(R.id.layoutTest),
                findViewById(R.id.layoutHistory)
        };
        View[] navItems = new View[]{
                findViewById(R.id.navHome),
                findViewById(R.id.navTest),
                findViewById(R.id.navHistory)
        };
        pills = new FrameLayout[]{
                findViewById(R.id.pillHome),
                findViewById(R.id.pillTest),
                findViewById(R.id.pillHistory)
        };
        icons = new ImageView[]{
                findViewById(R.id.icHome),
                findViewById(R.id.icTest),
                findViewById(R.id.icHistory)
        };
        labels = new TextView[]{
                findViewById(R.id.tvHome),
                findViewById(R.id.tvTest),
                findViewById(R.id.tvHistory)
        };

        for (int i = 0; i < navItems.length; i++) {
            final int index = i;
            navItems[i].setOnClickListener(v -> selectTab(index));
        }

        selectTab(0); // Home
















        // ----------------------------------------------- home layout all code ----------------------------------------------

        bindHomeViews();
        btnStart.setOnClickListener(v -> {
            if (isTestRunning) {
                cancelRunningTest();
            } else {
                selectTab(1);
                startFullSpeedTest();
            }
        });


        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSettingsSheet();
            }
        });

















        // ------------------------------------------- internet test code --------------------------------------------


        prefs = new AppPreferences(this);
        historyManager = new HistoryManager(this);
        servers = ServerRepository.loadServersFromAssets(this);

        pingTester = new PingTester();
        downloadTester = new DownloadTester();
        uploadTester = new UploadTester();



        bindViews();
        applyUnitLabels();
        resetUiToReady(false);
        resolveServer();
        setupListeners();















        // ------------------------------------------ history layout all code -----------------------------------------
        bindHistoryViews();
        setupRecyclerView();
        setupHistoryListeners();
        loadHistory();
        findViewById(R.id.btnSettingsHistory).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSettingsSheet();
            }
        });








        refreshLastTestCard();

    }




    // ----------------------------------------------- status bar code -----------------------------------------------
    private void setSystemBarColors() {
        getWindow().setStatusBarColor(Color.parseColor("#101110"));
        getWindow().setNavigationBarColor(Color.parseColor("#141615"));
        getWindow().getDecorView().setSystemUiVisibility(0);
    }













    // ----------------------------------------- nav and animation all method -------------------------------------------------
    private void selectTab(int index) {
        for (int i = 0; i < screens.length; i++) {
            boolean selected = (i == index);

            screens[i].setVisibility(selected ? View.VISIBLE : View.GONE);

            pills[i].setBackgroundResource(selected ? R.drawable.bg_nav_pill : 0);

            int color = ContextCompat.getColor(this, selected ? R.color.vn_mint : R.color.vn_muted);
            icons[i].setColorFilter(color);
            labels[i].setTextColor(color);
        }
    }




    // ---- Start button pulse rings ----
    @Override
    protected void onStart() {
        super.onStart();
        startRing(R.id.ringInner, 0);
        startRing(R.id.ringOuter, 1100);
    }



    @Override
    protected void onStop() {
        super.onStop();
        for (Animator a : ringAnimators) {
            a.cancel();
        }
        ringAnimators.clear();
    }



    private void startRing(int viewId, long startDelay) {
        View ring = findViewById(viewId);
        ring.setAlpha(0f);
        Animator animator = AnimatorInflater.loadAnimator(this, R.animator.ring_pulse);
        animator.setTarget(ring);
        animator.setStartDelay(startDelay);
        animator.start();
        ringAnimators.add(animator);
    }

























    // ------------------------------------------------------ home layout all method -------------------------------------------------
    private void bindHomeViews(){
        btnStart = findViewById(R.id.btnStart);
        homePlayCancelIc = findViewById(R.id.home_play_cancel_ic);
        tvLastDate = findViewById(R.id.tvLastDate);
        tvLastDownload = findViewById(R.id.tvLastDownload);
        tvLastUpload = findViewById(R.id.tvLastUpload);

        if (btnStart instanceof ViewGroup) {
            ViewGroup startGroup = (ViewGroup) btnStart;
            if (startGroup.getChildCount() > 1 && startGroup.getChildAt(1) instanceof TextView) {
                tvHomeStartLabel = (TextView) startGroup.getChildAt(1);
            }
        }
    }








    private void updateHomeStartButtonState(boolean running) {
        if (homePlayCancelIc != null) {
            homePlayCancelIc.setImageResource(running ? R.drawable.ic_close : R.drawable.ic_play);
        }
        if (tvHomeStartLabel != null) {
            tvHomeStartLabel.setText(running ? "CANCEL" : "START");
        }
    }






    private void refreshLastTestCard() {
        if (historyManager == null) return;

        List<TestHistoryItem> items = historyManager.getAllHistory();
        String unit = prefs != null ? prefs.getSpeedUnit() : currentUnit;

        if (items == null || items.isEmpty()) {
            if (tvLastDate != null) tvLastDate.setText("No test yet");
            if (tvLastDownload != null) tvLastDownload.setText("—");
            if (tvLastUpload != null) tvLastUpload.setText("—");
            updateLastTestUnitLabels(unit);
            return;
        }

        TestHistoryItem latest = items.get(0);
        if (tvLastDate != null) {
            tvLastDate.setText(formatLastTestDate(latest.timestamp));
        }
        if (tvLastDownload != null) {
            tvLastDownload.setText(SpeedFormatter.formatSpeed(latest.downloadMbps, unit));
        }
        if (tvLastUpload != null) {
            tvLastUpload.setText(SpeedFormatter.formatSpeed(latest.uploadMbps, unit));
        }
        updateLastTestUnitLabels(unit);
    }

    private void updateLastTestUnitLabels(String unit) {
        if (tvLastDownloadUnit == null && tvLastDownload != null && tvLastDownload.getParent() instanceof ViewGroup) {
            ViewGroup dlParent = (ViewGroup) tvLastDownload.getParent();
            if (dlParent.getChildCount() > 1 && dlParent.getChildAt(1) instanceof TextView) {
                tvLastDownloadUnit = (TextView) dlParent.getChildAt(1);
            }
        }
        if (tvLastUploadUnit == null && tvLastUpload != null && tvLastUpload.getParent() instanceof ViewGroup) {
            ViewGroup ulParent = (ViewGroup) tvLastUpload.getParent();
            if (ulParent.getChildCount() > 1 && ulParent.getChildAt(1) instanceof TextView) {
                tvLastUploadUnit = (TextView) ulParent.getChildAt(1);
            }
        }
        if (tvLastDownloadUnit != null) tvLastDownloadUnit.setText(unit);
        if (tvLastUploadUnit != null) tvLastUploadUnit.setText(unit);
    }

    private String formatLastTestDate(long timestamp) {
        if (timestamp <= 0L) return "";
        if (android.text.format.DateUtils.isToday(timestamp)) {
            java.text.SimpleDateFormat tf = new java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault());
            return "Today, " + tf.format(new java.util.Date(timestamp));
        }
        java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("dd MMM, h:mm a", java.util.Locale.getDefault());
        return df.format(new java.util.Date(timestamp));
    }











    // ------------------------------------------------ internet test all method ------------------------------------------------
    private void bindViews() {
        btnCloseTest = findViewById(R.id.btnCloseTest);
        gaugeArc = findViewById(R.id.gaugeArc);
        tvGaugeValue = findViewById(R.id.tvGaugeValue);
        tvGaugeUnit = findViewById(R.id.tvGaugeUnit);
        viewPhaseDot = findViewById(R.id.viewPhaseDot);
        tvPhase = findViewById(R.id.tvPhase);

        ivTickPing = findViewById(R.id.ivTickPing);
        ivTickDownload = findViewById(R.id.ivTickDownload);
        ivTickUpload = findViewById(R.id.ivTickUpload);

        pbPing = findViewById(R.id.pbPing);
        pbDownload = findViewById(R.id.pbDownload);
        pbUpload = findViewById(R.id.pbUpload);

        tvDownload = findViewById(R.id.tvDownload);
        tvDownloadUnit = findViewById(R.id.tvDownloadUnit);
        tvUpload = findViewById(R.id.tvUpload);
        tvUploadUnit = findViewById(R.id.tvUploadUnit);

        tvPing = findViewById(R.id.tvPing);
        tvJitter = findViewById(R.id.tvJitter);
        tvLoss = findViewById(R.id.tvLoss);

        btnPrimary = findViewById(R.id.btnPrimary);
        ivPrimaryIcon = findViewById(R.id.ivPrimaryIcon);
        tvPrimaryLabel = findViewById(R.id.tvPrimaryLabel);
        btnCancel = findViewById(R.id.btnCancel);
    }




    @Override
    protected void onResume() {
        super.onResume();
        setSystemBarColors();
        if (!isTestRunning) {
            applyUnitLabels();
            resolveServer();
        }
        loadHistory();
    }


    private void applyUnitLabels() {
        currentUnit = prefs.getSpeedUnit();
        tvGaugeUnit.setText(currentUnit);
        tvDownloadUnit.setText(currentUnit);
        tvUploadUnit.setText(currentUnit);
    }




    private void resolveServer() {
        if (servers == null || servers.isEmpty()) {
            servers = ServerRepository.loadServersFromAssets(this);
        }
        int manualId = prefs.getSelectedServerId();
        if (manualId != AppPreferences.AUTO_SERVER_ID && servers != null) {
            for (SpeedServer s : servers) {
                if (s.id == manualId) {
                    activeServer = s;
                    return;
                }
            }
        }

        if (servers != null && !servers.isEmpty()) {
            // resolveServer() এর ভেতর rankedReachableServers সেভ কর:
            ServerSelector.selectBestServer(servers, new ServerSelector.SelectionCallback() {
                @Override
                public void onServerSelected(SpeedServer bestServer, List<SpeedServer> rankedReachableServers) {
                    if (!isTestRunning && prefs.getSelectedServerId() == AppPreferences.AUTO_SERVER_ID) {
                        activeServer = bestServer;
                        rebuildServerQueue(bestServer, rankedReachableServers);
                    }
                }

                @Override
                public void onError(String message) {
                    // Fallback handled when test starts
                }
            });
        }
    }






    private void rebuildServerQueue(SpeedServer primary, List<SpeedServer> rankedList) {
        serverQueue.clear();
        if (primary != null) {
            serverQueue.add(primary);
        }
        if (rankedList != null) {
            for (SpeedServer s : rankedList) {
                if (!serverQueue.contains(s)) {
                    serverQueue.add(s);
                }
            }
        }
        if (servers != null) {
            for (SpeedServer s : servers) {
                if (!serverQueue.contains(s)) {
                    serverQueue.add(s);
                }
            }
        }
    }

    private boolean trySwitchToNextServer() {
        if (isCancelledByUser || !isTestRunning) return false;
        if (!serverQueue.isEmpty()) {
            serverQueue.poll();
        }
        if (serverQueue.isEmpty()) {
            return false;
        }
        activeServer = serverQueue.peek();
        return activeServer != null;
    }

















    private void setupListeners() {
        btnCloseTest.setOnClickListener(v -> {
            cancelRunningTest();
            finish();
        });

        btnPrimary.setOnClickListener(v -> {
            if (!isTestRunning) {
                startFullSpeedTest();
            }
        });

        btnCancel.setOnClickListener(v -> cancelRunningTest());
    }











    private void startFullSpeedTest() {
        if (!NetworkHelper.isConnected(this)) {
            Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show();
            return;
        }

        applyUnitLabels();
        currentNetworkType = NetworkHelper.getNetworkType(this);

        if (servers == null || servers.isEmpty()) {
            servers = ServerRepository.loadServersFromAssets(this);
        }

        isTestRunning = true;
        isCancelledByUser = false;

        finalPingMs = 0.0;
        finalJitterMs = 0.0;
        finalLossPct = 0.0;
        finalDownloadMbps = 0.0;
        finalUploadMbps = 0.0;

        resetProgressAndStatsForNewRun();
        setRunningButtonState(true);

        if (activeServer != null) {
            runPingPhase(activeServer);
        } else if (servers != null && !servers.isEmpty()) {
            tvPhase.setText("Ping");
            setDotActive(true);
            ServerSelector.selectBestServer(servers, new ServerSelector.SelectionCallback() {
                @Override
                public void onServerSelected(SpeedServer bestServer, List<SpeedServer> allTestedServers) {
                    if (!isTestRunning || isCancelledByUser) return;
                    activeServer = bestServer;
                    runPingPhase(activeServer);
                }

                @Override
                public void onError(String message) {
                    if (!isTestRunning || isCancelledByUser) return;
                    handleTestFailure("No reachable server found");
                }
            });
        } else {
            handleTestFailure("Server list is empty");
        }
    }







    private void runPingPhase(SpeedServer server) {
        if (!isTestRunning || isCancelledByUser) return;

        tvPhase.setText("Ping");
        tvGaugeUnit.setText("ms");
        setDotActive(true);
        pbPing.setProgress(0);
        ivTickPing.setVisibility(View.GONE);

        pingTester.startPingTest(server.pingUrl, new PingTester.PingCallback() {
            @Override
            public void onProgress(int progressPercent, double currentPingMs, double currentJitterMs, double currentLossPercent) {
                if (!isTestRunning || isCancelledByUser) return;
                pbPing.setProgress(progressPercent);

                if (currentPingMs >= 0) {
                    tvGaugeValue.setText(String.format(Locale.US, "%.0f", currentPingMs));
                    // 0..160 ms স্কেলে gaugeArc দেখানো হচ্ছে
                    gaugeArc.setProgress(SpeedFormatter.mbpsToGaugeProgress(currentPingMs));
                    tvPing.setText(String.format(Locale.US, "%.0f", currentPingMs));
                    tvJitter.setText(String.format(Locale.US, "%.1f", currentJitterMs));
                }
                tvLoss.setText(String.format(Locale.US, "%.1f", currentLossPercent));
            }

            @Override
            public void onComplete(PingResult result) {
                if (!isTestRunning || isCancelledByUser) return;

                finalPingMs = result.pingMs;
                finalJitterMs = result.jitterMs;
                finalLossPct = result.packetLossPercent;

                pbPing.setProgress(100);
                ivTickPing.setVisibility(View.VISIBLE);

                tvPing.setText(String.format(Locale.US, "%.0f", finalPingMs));
                tvJitter.setText(String.format(Locale.US, "%.1f", finalJitterMs));
                tvLoss.setText(String.format(Locale.US, "%.1f", finalLossPct));

                tvGaugeValue.setText(String.format(Locale.US, "%.0f", finalPingMs));
                gaugeArc.setProgress(SpeedFormatter.mbpsToGaugeProgress(finalPingMs));

                runDownloadPhase(server);
            }

            @Override
            public void onCancelled() {
                finishCancelledState();
            }

            @Override
            public void onError(String message) {
                if (isCancelledByUser) {
                    finishCancelledState();
                } else if (trySwitchToNextServer()) {
                    runPingPhase(activeServer);
                } else {
                    handleTestFailure("No reachable server found");
                }
            }
        });
    }







    private void runDownloadPhase(SpeedServer server) {
        if (!isTestRunning || isCancelledByUser) return;

        tvPhase.setText("Download");
        tvGaugeUnit.setText(currentUnit);
        setDotActive(true);
        pbDownload.setProgress(0);
        ivTickDownload.setVisibility(View.GONE);
        gaugeArc.setProgress(0);
        tvGaugeValue.setText(SpeedFormatter.formatSpeed(0.0, currentUnit));

        downloadTester.startDownloadTest(server.dlUrl, new DownloadTester.DownloadCallback() {
            @Override
            public void onProgress(int progressPercent, double currentMbps) {
                if (!isTestRunning || isCancelledByUser) return;
                pbDownload.setProgress(progressPercent);
                tvGaugeValue.setText(SpeedFormatter.formatSpeed(currentMbps, currentUnit));
                gaugeArc.setProgress(SpeedFormatter.mbpsToGaugeProgress(currentMbps));
            }

            @Override
            public void onComplete(double finalMbps) {
                if (!isTestRunning || isCancelledByUser) return;

                finalDownloadMbps = finalMbps;
                pbDownload.setProgress(100);
                ivTickDownload.setVisibility(View.VISIBLE);

                tvDownload.setText(SpeedFormatter.formatSpeed(finalDownloadMbps, currentUnit));
                tvGaugeValue.setText(SpeedFormatter.formatSpeed(finalDownloadMbps, currentUnit));
                gaugeArc.setProgress(SpeedFormatter.mbpsToGaugeProgress(finalDownloadMbps));

                runUploadPhase(server);
            }

            @Override
            public void onCancelled() {
                finishCancelledState();
            }

            @Override
            public void onError(String message) {
                if (isCancelledByUser) {
                    finishCancelledState();
                } else if (trySwitchToNextServer()) {
                    runDownloadPhase(activeServer);
                } else {
                    handleTestFailure(message);
                }
            }
        });
    }







    private void runUploadPhase(SpeedServer server) {
        if (!isTestRunning || isCancelledByUser) return;

        tvPhase.setText("Upload");
        tvGaugeUnit.setText(currentUnit);
        setDotActive(true);
        pbUpload.setProgress(0);
        ivTickUpload.setVisibility(View.GONE);
        gaugeArc.setProgress(0);
        tvGaugeValue.setText(SpeedFormatter.formatSpeed(0.0, currentUnit));

        uploadTester.startUploadTest(server.ulUrl, new UploadTester.UploadCallback() {
            @Override
            public void onProgress(int progressPercent, double currentMbps) {
                if (!isTestRunning || isCancelledByUser) return;
                pbUpload.setProgress(progressPercent);
                tvGaugeValue.setText(SpeedFormatter.formatSpeed(currentMbps, currentUnit));
                gaugeArc.setProgress(SpeedFormatter.mbpsToGaugeProgress(currentMbps));
            }

            @Override
            public void onComplete(double finalMbps) {
                if (!isTestRunning || isCancelledByUser) return;

                finalUploadMbps = finalMbps;
                pbUpload.setProgress(100);
                ivTickUpload.setVisibility(View.VISIBLE);

                tvUpload.setText(SpeedFormatter.formatSpeed(finalUploadMbps, currentUnit));
                tvGaugeValue.setText(SpeedFormatter.formatSpeed(finalUploadMbps, currentUnit));
                gaugeArc.setProgress(SpeedFormatter.mbpsToGaugeProgress(finalUploadMbps));

                completeAllPhases();
            }

            @Override
            public void onCancelled() {
                finishCancelledState();
            }

            @Override
            public void onError(String message) {
                if (isCancelledByUser) {
                    finishCancelledState();
                } else if (trySwitchToNextServer()) {
                    runUploadPhase(activeServer);
                } else {
                    handleTestFailure(message);
                }
            }
        });
    }







    private void completeAllPhases() {
        isTestRunning = false;
        setDotActive(false);
        tvPhase.setText("Done");
        tvGaugeUnit.setText(currentUnit);

        if (prefs.isSaveResultsEnabled()) {
            TestHistoryItem item = new TestHistoryItem(
                    System.currentTimeMillis(),
                    System.currentTimeMillis(),
                    currentNetworkType,
                    activeServer != null ? activeServer.name : "Unknown Server",
                    finalPingMs,
                    finalJitterMs,
                    finalLossPct,
                    finalDownloadMbps,
                    finalUploadMbps
            );

            boolean saved = historyManager.addHistoryItem(item);
            if (saved) {
                refreshHistoryView();
                CustomToast.show(this, "Result saved to History");
            } else {
                CustomToast.show(this, "Memory full");
            }
        }

        setRunningButtonState(false);
        tvPrimaryLabel.setText("Again Test");
        refreshLastTestCard();
    }







    private void resetProgressAndStatsForNewRun() {
        pbPing.setProgress(0);
        pbDownload.setProgress(0);
        pbUpload.setProgress(0);

        ivTickPing.setVisibility(View.GONE);
        ivTickDownload.setVisibility(View.GONE);
        ivTickUpload.setVisibility(View.GONE);

        tvDownload.setText("—");
        tvUpload.setText("—");
        tvPing.setText("—");
        tvJitter.setText("—");
        tvLoss.setText("—");

        gaugeArc.setProgress(0);
        tvGaugeValue.setText(SpeedFormatter.formatSpeed(0.0, currentUnit));
    }



    private void cancelRunningTest() {
        if (!isTestRunning && !isCancelledByUser) return;
        isCancelledByUser = true;
        isTestRunning = false;

        pingTester.cancel();
        downloadTester.cancel();
        uploadTester.cancel();

        finishCancelledState();
    }




    private void finishCancelledState() {
        isTestRunning = false;
        isCancelledByUser = false;
        resetUiToReady(false);
    }



    private void handleTestFailure(String message) {
        isTestRunning = false;
        isCancelledByUser = false;
        setDotActive(false);
        tvPhase.setText("Ready");
        tvGaugeUnit.setText(currentUnit);
        setRunningButtonState(false);
        tvPrimaryLabel.setText("Start Test");
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }




    private void resetUiToReady(boolean keepAgainLabel) {
        setDotActive(false);
        tvPhase.setText("Ready");
        tvGaugeUnit.setText(currentUnit);
        gaugeArc.setProgress(0);
        tvGaugeValue.setText(SpeedFormatter.formatSpeed(0.0, currentUnit));

        pbPing.setProgress(0);
        pbDownload.setProgress(0);
        pbUpload.setProgress(0);

        ivTickPing.setVisibility(View.GONE);
        ivTickDownload.setVisibility(View.GONE);
        ivTickUpload.setVisibility(View.GONE);

        tvDownload.setText("—");
        tvUpload.setText("—");
        tvPing.setText("—");
        tvJitter.setText("—");
        tvLoss.setText("—");

        setRunningButtonState(false);
        tvPrimaryLabel.setText(keepAgainLabel ? "Again Test" : "Start Test");
    }


    private void setRunningButtonState(boolean running) {
        updateHomeStartButtonState(running);
        btnPrimary.setVisibility(running ? View.GONE : View.VISIBLE);
        btnCancel.setVisibility(running ? View.VISIBLE : View.GONE);
        if (ivPrimaryIcon != null) {
            ivPrimaryIcon.setVisibility(running ? View.GONE : View.VISIBLE);
        }
    }

    private void setDotActive(boolean active) {
        if (active) {
            viewPhaseDot.setBackgroundResource(R.drawable.bg_dot_active);
            AlphaAnimation blink = new AlphaAnimation(1.0f, 0.2f);
            blink.setDuration(450);
            blink.setRepeatMode(Animation.REVERSE);
            blink.setRepeatCount(Animation.INFINITE);
            viewPhaseDot.startAnimation(blink);
        } else {
            viewPhaseDot.clearAnimation();
            viewPhaseDot.setAlpha(1.0f);
            viewPhaseDot.setBackgroundResource(R.drawable.bg_dot);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pingTester.cancel();
        downloadTester.cancel();
        uploadTester.cancel();
    }

























    // ---------------------------------------------------- history layout all method --------------------------------------------------------
    private void bindHistoryViews() {
        tvHistoryCount = findViewById(R.id.tvHistoryCount);
        btnClearAll = findViewById(R.id.btnClearAll);
        layoutConfirmClear = findViewById(R.id.layoutConfirmClear);
        btnClearCancel = findViewById(R.id.btnClearCancel);
        btnClearConfirm = findViewById(R.id.btnClearConfirm);

        rvHistory = findViewById(R.id.rvHistory);
        layoutHistoryEmpty = findViewById(R.id.layoutHistoryEmpty);
    }


    private void setupRecyclerView() {
        adapter = new HistoryAdapter((item, position) -> {
            historyManager.deleteItemById(item.id);
            CustomToast.show(this, "Result deleted to History");
            loadHistory();
            refreshLastTestCard();
        });

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(adapter);
    }


    private void setupHistoryListeners() {

        btnClearAll.setOnClickListener(v -> {
            btnClearAll.setVisibility(View.GONE);
            layoutConfirmClear.setVisibility(View.VISIBLE);
        });

        btnClearCancel.setOnClickListener(v -> hideConfirmClear());

        btnClearConfirm.setOnClickListener(v -> {
            historyManager.clearAllHistory();
            CustomToast.show(this, "History cleared");
            hideConfirmClear();
            loadHistory();
            refreshLastTestCard();
        });

    }




    private void loadHistory() {
        List<TestHistoryItem> items = historyManager.getAllHistory();
        String unit = prefs.getSpeedUnit();
        adapter.setItems(items, unit);

        int count = items != null ? items.size() : 0;
        updateCountAndEmptyState(count);
    }



    private void refreshHistoryView() {
        if (adapter == null || historyManager == null) {
            return;
        }

        List<TestHistoryItem> items = historyManager.getAllHistory();
        String unit = prefs != null ? prefs.getSpeedUnit() : AppPreferences.UNIT_MBPS;
        adapter.setItems(items, unit);

        int count = items != null ? items.size() : 0;
        if (tvHistoryCount != null) {
            tvHistoryCount.setText(count == 1 ? "1 result" : count + " results");
        }

        if (count == 0) {
            if (rvHistory != null) rvHistory.setVisibility(View.GONE);
            if (layoutHistoryEmpty != null) layoutHistoryEmpty.setVisibility(View.VISIBLE);
            if (btnClearAll != null) btnClearAll.setVisibility(View.GONE);
            if (layoutConfirmClear != null) layoutConfirmClear.setVisibility(View.GONE);
        } else {
            if (rvHistory != null) rvHistory.setVisibility(View.VISIBLE);
            if (layoutHistoryEmpty != null) layoutHistoryEmpty.setVisibility(View.GONE);
            if (layoutConfirmClear == null || layoutConfirmClear.getVisibility() != View.VISIBLE) {
                if (btnClearAll != null) btnClearAll.setVisibility(View.VISIBLE);
            }
        }
    }



    private void updateCountAndEmptyState(int count) {
        if (count == 1) {
            tvHistoryCount.setText("1 result");
        } else {
            tvHistoryCount.setText(String.format(Locale.US, "%d results", count));
        }

        if (count == 0) {
            rvHistory.setVisibility(View.GONE);
            layoutHistoryEmpty.setVisibility(View.VISIBLE);
            btnClearAll.setVisibility(View.GONE);
            layoutConfirmClear.setVisibility(View.GONE);
        } else {
            rvHistory.setVisibility(View.VISIBLE);
            layoutHistoryEmpty.setVisibility(View.GONE);
            if (layoutConfirmClear.getVisibility() != View.VISIBLE) {
                btnClearAll.setVisibility(View.VISIBLE);
            }
        }
    }

    private void hideConfirmClear() {
        layoutConfirmClear.setVisibility(View.GONE);
        if (adapter.getItemCount() > 0) {
            btnClearAll.setVisibility(View.VISIBLE);
        } else {
            btnClearAll.setVisibility(View.GONE);
        }
    }























    // ----------------------------------------------------- setting bottom sheet all method--------------------------------------------
    private void openSettingsSheet() {
        SettingsBottomSheet sheet = new SettingsBottomSheet();
        sheet.setOnUnitChangedListener(newUnit -> {
            currentUnit = newUnit;
            applyUnitLabels();

            if (!isTestRunning) {
                if (finalDownloadMbps > 0) {
                    tvDownload.setText(SpeedFormatter.formatSpeed(finalDownloadMbps, currentUnit));
                }
                if (finalUploadMbps > 0) {
                    tvUpload.setText(SpeedFormatter.formatSpeed(finalUploadMbps, currentUnit));
                }
                if (finalUploadMbps > 0) {
                    tvGaugeValue.setText(SpeedFormatter.formatSpeed(finalUploadMbps, currentUnit));
                } else if (finalDownloadMbps > 0) {
                    tvGaugeValue.setText(SpeedFormatter.formatSpeed(finalDownloadMbps, currentUnit));
                } else {
                    tvGaugeValue.setText(SpeedFormatter.formatSpeed(0.0, currentUnit));
                }
            }

            refreshHistoryView();
            refreshLastTestCard();
        });

        sheet.show(getSupportFragmentManager(), "SettingsBottomSheet");
    }



}