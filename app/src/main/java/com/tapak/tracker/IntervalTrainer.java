package com.tapak.tracker;

/**
 * v2.2.0 (fitur 4) — Latihan interval: fase kerja (lari cepat) dan
 * fase istirahat (jalan/pelan) bergantian selama N putaran. Dipicu dari
 * timer perekaman di MainActivity; memberi tahu lewat callback saat fase
 * berganti supaya VoiceFeedback bisa mengumumkannya.
 */
public class IntervalTrainer {

    public interface IntervalListener {
        void onPhaseChange(boolean isWork, int round, int totalRounds);
        void onFinished();
    }

    private final int workSec;
    private final int restSec;
    private final int totalRounds;
    private IntervalListener listener;
    private boolean active = false;
    private boolean inWork = true;
    private int currentRound = 1;
    private long phaseStartElapsedSec = 0;

    public IntervalTrainer(int workSec, int restSec, int rounds) {
        this.workSec = Math.max(10, workSec);
        this.restSec = Math.max(10, restSec);
        this.totalRounds = Math.max(1, rounds);
    }

    public void setListener(IntervalListener l) {
        this.listener = l;
    }

    public void start(long elapsedSec) {
        active = true;
        inWork = true;
        currentRound = 1;
        phaseStartElapsedSec = elapsedSec;
        if (listener != null) listener.onPhaseChange(true, 1, totalRounds);
    }

    public void stop() {
        active = false;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isWorkPhase() {
        return inWork;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public int getTotalRounds() {
        return totalRounds;
    }

    /** Sisa detik fase saat ini (0 bila tidak aktif). */
    public long remainingSec(long elapsedSec) {
        if (!active) return 0;
        long phaseLen = inWork ? workSec : restSec;
        long used = elapsedSec - phaseStartElapsedSec;
        return Math.max(0, phaseLen - used);
    }

    /** Dipanggil tiap detik dari timer; mengurus pergantian fase. */
    public void tick(long elapsedSec) {
        if (!active) return;
        long phaseLen = inWork ? workSec : restSec;
        if (elapsedSec - phaseStartElapsedSec >= phaseLen) {
            phaseStartElapsedSec = elapsedSec;
            if (inWork) {
                inWork = false;
                if (listener != null) listener.onPhaseChange(false, currentRound, totalRounds);
            } else {
                if (currentRound >= totalRounds) {
                    active = false;
                    if (listener != null) listener.onFinished();
                } else {
                    currentRound++;
                    inWork = true;
                    if (listener != null) listener.onPhaseChange(true, currentRound, totalRounds);
                }
            }
        }
    }

    public String statusText(long elapsedSec) {
        if (!active) return "";
        return (inWork ? "Interval kerja" : "Istirahat") + " " + currentRound + "/" + totalRounds
                + " • sisa " + remainingSec(elapsedSec) + " dtk";
    }
}
