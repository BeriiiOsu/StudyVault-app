package com.beriii.studyvault.controller;

import android.os.CountDownTimer;

import com.beriii.studyvault.model.dao.PomodoroSessionDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.PomodoroSession;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.PrefManager;

public class PomodoroController {
    public enum State { IDLE, WORK_RUNNING, WORK_PAUSED, BREAK_RUNNING, BREAK_PAUSED }

    public interface PomodoroView {
        void onTick(long millisRemaining);
        void onStateChanged(State state, boolean isWork);
        void onSessionComplete(boolean wasWork);
        void onSessionsCountUpdated(int todayCount);
    }

    private PomodoroView view;
    private final PomodoroSessionDao sessionDao;
    private final AppExecutors executors;
    private State state = State.IDLE;
    private CountDownTimer timer;
    private long remainingMillis;
    private int completedPomodoros;

    public PomodoroController(Database db) {
        this.sessionDao = new PomodoroSessionDao(db);
        this.executors = AppExecutors.getInstance();
    }

    public void attachView(PomodoroView view) {
        this.view = view;
    }
    public void detachView() {
        this.view = null;
    }

    public State getState() {
        return state;
    }

    public void start() {
        if (state == State.IDLE || state == State.WORK_PAUSED || state == State.BREAK_PAUSED) {
            boolean isWork = (state == State.IDLE || state == State.WORK_PAUSED);
            if (state == State.IDLE) {
                PrefManager prefs = PrefManager.getInstance();
                remainingMillis = prefs.getWorkDuration() * 60000L;
            }
            state = isWork ? State.WORK_RUNNING : State.BREAK_RUNNING;
            if (view != null) view.onStateChanged(state, isWork);
            startTimer();
        }
    }

    public void pause() {
        if (timer != null) timer.cancel();
        if (state == State.WORK_RUNNING) {
            state = State.WORK_PAUSED;
            if (view != null) view.onStateChanged(state, true);
        } else if (state == State.BREAK_RUNNING) {
            state = State.BREAK_PAUSED;
            if (view != null) view.onStateChanged(state, false);
        }
    }

    public void reset() {
        if (timer != null) timer.cancel();
        state = State.IDLE;
        remainingMillis = PrefManager.getInstance().getWorkDuration() * 60000L;
        if (view != null) {
            view.onStateChanged(state, true);
            view.onTick(remainingMillis);
        }
    }

    public void skip() {
        if (timer != null) timer.cancel();
        boolean wasWork = (state == State.WORK_RUNNING || state == State.WORK_PAUSED);
        onTimerFinished(wasWork);
    }

    public void loadTodaySessions() {
        executors.diskIO().execute(() -> {
            int count = sessionDao.getTodayWorkSessions();
            executors.mainThread().execute(() -> {
                if (view != null) view.onSessionsCountUpdated(count);
            });
        });
    }

    private void startTimer() {
        timer = new CountDownTimer(remainingMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis = millisUntilFinished;
                if (view != null) view.onTick(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                remainingMillis = 0;
                boolean wasWork = (state == State.WORK_RUNNING);
                onTimerFinished(wasWork);
            }
        }.start();
    }

    private void onTimerFinished(boolean wasWork) {
        if (wasWork) {
            completedPomodoros++;
            saveSession(PrefManager.getInstance().getWorkDuration(), "work");

            PrefManager prefs = PrefManager.getInstance();
            boolean isLongBreak = (completedPomodoros % 4 == 0);
            remainingMillis = (isLongBreak ? prefs.getLongBreak() : prefs.getShortBreak()) * 60000L;
            state = State.IDLE;
        } else {
            saveSession(PrefManager.getInstance().getShortBreak(), "break");
            remainingMillis = PrefManager.getInstance().getWorkDuration() * 60000L;
            state = State.IDLE;
        }

        if (view != null) {
            view.onSessionComplete(wasWork);
            view.onStateChanged(state, true);
            view.onTick(remainingMillis);
        }
        loadTodaySessions();
    }

    private void saveSession(int duration, String type) {
        executors.diskIO().execute(() -> {
            PomodoroSession session = new PomodoroSession();
            session.setDurationMinutes(duration);
            session.setType(type);
            session.setCompletedAt(System.currentTimeMillis());
            sessionDao.insert(session);
        });
    }
}
