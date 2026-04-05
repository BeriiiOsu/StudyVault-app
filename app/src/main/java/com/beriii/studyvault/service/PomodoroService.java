package com.beriii.studyvault.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.dao.PomodoroSessionDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.PomodoroSession;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.GameEngine;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.view.activity.MainActivity;

import java.util.Locale;

public class PomodoroService extends Service {

    public enum State { IDLE, WORK_RUNNING, WORK_PAUSED, BREAK_RUNNING, BREAK_PAUSED }

    public interface PomodoroListener {
        void onTick(long millisRemaining);
        void onStateChanged(State state, boolean isWork);
        void onSessionComplete(boolean wasWork);
        void onSessionsCountUpdated(int todayCount);
        void onAlarmStateChanged(boolean isPlaying);
    }

    private static final String CHANNEL_ID = "pomodoro_channel";
    private static final String CHANNEL_FINISH = "pomodoro_finish_channel";
    private static final int NOTIFICATION_ID = 1001;

    public static final String ACTION_START = "com.beriii.studyvault.ACTION_START";
    public static final String ACTION_PAUSE = "com.beriii.studyvault.ACTION_PAUSE";
    public static final String ACTION_RESET = "com.beriii.studyvault.ACTION_RESET";
    public static final String ACTION_SKIP = "com.beriii.studyvault.ACTION_SKIP";
    public static final String ACTION_STOP_ALARM = "com.beriii.studyvault.ACTION_STOP_ALARM";

    private final IBinder binder = new PomodoroBinder();
    private PomodoroListener listener;
    private CountDownTimer timer;
    private State state = State.IDLE;
    private long remainingMillis;
    private long totalMillis;
    private int completedPomodoros;
    private PomodoroSessionDao sessionDao;
    private MediaPlayer mediaPlayer;
    private boolean isResetting = false;
    private boolean nextIsBreak = false;
    private boolean alarmPlaying = false;

    public class PomodoroBinder extends Binder {
        public PomodoroService getService() {
            return PomodoroService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannels();
        sessionDao = new PomodoroSessionDao(Database.getInstance(this));
        PrefManager prefs = PrefManager.getInstance();
        if (prefs != null) {
            remainingMillis = prefs.getWorkDuration() * 60000L;
            totalMillis = remainingMillis;
        } else {
            remainingMillis = 25 * 60000L;
            totalMillis = remainingMillis;
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            switch (intent.getAction()) {
                case ACTION_START: start(); break;
                case ACTION_PAUSE: pause(); break;
                case ACTION_RESET: reset(); break;
                case ACTION_SKIP: skip(); break;
                case ACTION_STOP_ALARM: stopAlarm(); break;
            }
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        return true;
    }

    @Override
    public void onRebind(Intent intent) {
        super.onRebind(intent);
    }

    public void setListener(PomodoroListener listener) {
        this.listener = listener;
    }

    public State getState() { return state; }
    public long getRemainingMillis() { return remainingMillis; }
    public long getTotalMillis() { return totalMillis; }
    public boolean isAlarmPlaying() { return alarmPlaying; }

    public boolean isWork() {
        if (state == State.WORK_RUNNING || state == State.WORK_PAUSED) return true;
        if (state == State.BREAK_RUNNING || state == State.BREAK_PAUSED) return false;
        // IDLE — check what's next
        return !nextIsBreak;
    }

    public boolean isRunningOrPaused() {
        return state != State.IDLE;
    }

    // ── Timer controls ──────────────────────────────────────────────

    public void start() {
        if (state == State.IDLE || state == State.WORK_PAUSED || state == State.BREAK_PAUSED) {
            isResetting = false;

            boolean isWork;
            if (state == State.IDLE) {
                // Determine if this should be a work or break session
                isWork = !nextIsBreak;
                PrefManager prefs = PrefManager.getInstance();
                if (isWork) {
                    remainingMillis = prefs.getWorkDuration() * 60000L;
                } else {
                    boolean isLongBreak = (completedPomodoros > 0 && completedPomodoros % 4 == 0);
                    remainingMillis = (isLongBreak ? prefs.getLongBreak() : prefs.getShortBreak()) * 60000L;
                }
                totalMillis = remainingMillis;
            } else {
                isWork = (state == State.WORK_PAUSED);
            }

            state = isWork ? State.WORK_RUNNING : State.BREAK_RUNNING;
            if (listener != null) listener.onStateChanged(state, isWork);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, buildNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIFICATION_ID, buildNotification());
            }
            startTimer();
        }
    }

    public void pause() {
        if (timer != null) timer.cancel();
        if (state == State.WORK_RUNNING) {
            state = State.WORK_PAUSED;
            if (listener != null) listener.onStateChanged(state, true);
        } else if (state == State.BREAK_RUNNING) {
            state = State.BREAK_PAUSED;
            if (listener != null) listener.onStateChanged(state, false);
        }
        updateNotification();
    }

    public void reset() {
        isResetting = true;
        if (timer != null) timer.cancel();
        stopAlarm();
        state = State.IDLE;
        nextIsBreak = false;
        PrefManager prefs = PrefManager.getInstance();
        remainingMillis = prefs.getWorkDuration() * 60000L;
        totalMillis = remainingMillis;
        if (listener != null) {
            listener.onStateChanged(state, true);
            listener.onTick(remainingMillis);
        }
        stopForeground(true);
        stopSelf();
    }

    public void skip() {
        isResetting = false;
        if (timer != null) timer.cancel();
        boolean wasWork = (state == State.WORK_RUNNING || state == State.WORK_PAUSED);
        onTimerFinished(wasWork);
    }

    public void stopAlarm() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
        alarmPlaying = false;
        if (listener != null) listener.onAlarmStateChanged(false);

        // Dismiss the finish notification
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.cancel(NOTIFICATION_ID + 1);
    }

    public void loadTodaySessions() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            int count = sessionDao.getTodayWorkSessions();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (listener != null) listener.onSessionsCountUpdated(count);
            });
        });
    }

    // ── Internal timer ──────────────────────────────────────────────

    private void startTimer() {
        timer = new CountDownTimer(remainingMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (isResetting) return;
                remainingMillis = millisUntilFinished;
                if (listener != null) listener.onTick(millisUntilFinished);
                updateNotification();
            }

            @Override
            public void onFinish() {
                if (isResetting) return;
                remainingMillis = 0;
                boolean wasWork = (state == State.WORK_RUNNING);
                onTimerFinished(wasWork);
            }
        }.start();
    }

    private void onTimerFinished(boolean wasWork) {
        if (isResetting) return;

        playAlarmSound();
        showFinishNotification(wasWork);

        if (wasWork) {
            completedPomodoros++;
            saveSession(PrefManager.getInstance().getWorkDuration(), "work");
            GameEngine.onPomodoroCompleted(this);
            nextIsBreak = true;
        } else {
            saveSession(PrefManager.getInstance().getShortBreak(), "break");
            nextIsBreak = false;
        }

        // Prepare for next session display
        PrefManager prefs = PrefManager.getInstance();
        if (nextIsBreak) {
            boolean isLongBreak = (completedPomodoros % 4 == 0);
            remainingMillis = (isLongBreak ? prefs.getLongBreak() : prefs.getShortBreak()) * 60000L;
        } else {
            remainingMillis = prefs.getWorkDuration() * 60000L;
        }
        totalMillis = remainingMillis;
        state = State.IDLE;

        if (listener != null) {
            listener.onSessionComplete(wasWork);
            listener.onStateChanged(state, !nextIsBreak);
            listener.onTick(remainingMillis);
        }
        loadTodaySessions();

        stopForeground(true);
    }

    private void saveSession(int duration, String type) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            PomodoroSession session = new PomodoroSession();
            session.setDurationMinutes(duration);
            session.setType(type);
            session.setCompletedAt(System.currentTimeMillis());
            sessionDao.insert(session);
        });
    }

    // ── Sound ───────────────────────────────────────────────────────

    private void playAlarmSound() {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
                mediaPlayer = null;
            }
            String uriStr = PrefManager.getInstance().getTimerSound();
            Uri alarmUri;
            if (uriStr != null && !uriStr.isEmpty() && !uriStr.equals("default")) {
                alarmUri = Uri.parse(uriStr);
            } else {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (alarmUri == null) {
                    alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                }
            }
            mediaPlayer = MediaPlayer.create(this, alarmUri);
            if (mediaPlayer != null) {
                mediaPlayer.setLooping(true);
                alarmPlaying = true;
                if (listener != null) listener.onAlarmStateChanged(true);
                mediaPlayer.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ── Notifications ───────────────────────────────────────────────

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Pomodoro Timer", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shows the running Pomodoro timer");
            channel.setShowBadge(false);

            NotificationChannel finishChannel = new NotificationChannel(
                    CHANNEL_FINISH, "Pomodoro Finished", NotificationManager.IMPORTANCE_HIGH);
            finishChannel.setDescription("Alerts when a Pomodoro session finishes");

            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(channel);
            nm.createNotificationChannel(finishChannel);
        }
    }

    private Notification buildNotification() {
        String timeStr = formatMillis(remainingMillis);
        boolean isWorkSession = (state == State.WORK_RUNNING || state == State.WORK_PAUSED);
        String title = isWorkSession ? "Work Session" : "Break Time";
        boolean isPaused = (state == State.WORK_PAUSED || state == State.BREAK_PAUSED);

        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, openIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(title)
                .setContentText(isPaused ? "Paused — " + timeStr : timeStr + " remaining")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(contentIntent)
                .setSilent(true);

        if (state == State.WORK_RUNNING || state == State.BREAK_RUNNING) {
            Intent pauseIntent = new Intent(this, PomodoroService.class);
            pauseIntent.setAction(ACTION_PAUSE);
            PendingIntent pausePI = PendingIntent.getService(this, 1, pauseIntent,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            builder.addAction(0, "Pause", pausePI);
        } else if (state == State.WORK_PAUSED || state == State.BREAK_PAUSED) {
            Intent startIntent = new Intent(this, PomodoroService.class);
            startIntent.setAction(ACTION_START);
            PendingIntent startPI = PendingIntent.getService(this, 2, startIntent,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            builder.addAction(0, "Resume", startPI);
        }

        Intent resetIntent = new Intent(this, PomodoroService.class);
        resetIntent.setAction(ACTION_RESET);
        PendingIntent resetPI = PendingIntent.getService(this, 3, resetIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        builder.addAction(0, "Reset", resetPI);

        return builder.build();
    }

    private void updateNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(NOTIFICATION_ID, buildNotification());
    }

    private void showFinishNotification(boolean wasWork) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 10, openIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Stop alarm action button
        Intent stopAlarmIntent = new Intent(this, PomodoroService.class);
        stopAlarmIntent.setAction(ACTION_STOP_ALARM);
        PendingIntent stopAlarmPI = PendingIntent.getService(this, 11, stopAlarmIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_FINISH)
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(wasWork ? "Work session complete!" : "Break is over!")
                .setContentText(wasWork ? "Time for a break." : "Ready to focus?")
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .addAction(0, "Stop Alarm", stopAlarmPI)
                .build();

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(NOTIFICATION_ID + 1, notification);
    }

    private String formatMillis(long millis) {
        long minutes = millis / 60000;
        long seconds = (millis % 60000) / 1000;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    @Override
    public void onDestroy() {
        if (timer != null) timer.cancel();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }
}
