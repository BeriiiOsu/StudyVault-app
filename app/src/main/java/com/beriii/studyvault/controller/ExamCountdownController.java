package com.beriii.studyvault.controller;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.beriii.studyvault.model.dao.ExamCountdownDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.ExamCountdown;
import com.beriii.studyvault.receiver.ExamAlarmReceiver;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.GameEngine;

import java.util.List;

public class ExamCountdownController {
    public interface ExamCountdownView {
        void onCountdownsLoaded(List<ExamCountdown> countdowns);
        void onCountdownSaved(long id);
        void onCountdownDeleted();
    }

    private ExamCountdownView view;
    private final ExamCountdownDao examDao;
    private final AppExecutors executors;
    private Context context;

    public ExamCountdownController(Database db) {
        this.examDao = new ExamCountdownDao(db);
        this.executors = AppExecutors.getInstance();
    }

    public void attachView(ExamCountdownView view) { this.view = view; }
    public void setContext(Context context) { this.context = context; }
    public void detachView() { this.view = null; this.context = null; }

    public void loadCountdowns() {
        executors.diskIO().execute(() -> {
            List<ExamCountdown> exams = examDao.getUpcoming();
            executors.mainThread().execute(() -> {
                if (view != null) view.onCountdownsLoaded(exams);
            });
        });
    }

    public void saveCountdown(ExamCountdown exam) {
        executors.diskIO().execute(() -> {
            long id;
            boolean isNew = (exam.getId() == 0);

            if (exam.getId() > 0) {
                examDao.update(exam);
                id = exam.getId();
            } else {
                id = examDao.insert(exam);
            }

            if (context != null && isNew) {
                GameEngine.onExamAdded(context);
            }

            if (context != null) {
                scheduleExamAlarm(context, id, exam.getSubject(), exam.getExamDate());
            }
            
            executors.mainThread().execute(() -> {
                if (view != null) view.onCountdownSaved(id);
            });
        });
    }

    public void deleteCountdown(long id) {
        executors.diskIO().execute(() -> {
            if (context != null) {
                cancelExamAlarm(context, id);
            }
            examDao.delete(id);
            executors.mainThread().execute(() -> {
                if (view != null) view.onCountdownDeleted();
            });
        });
    }


    private void scheduleExamAlarm(Context context, long examId, String subject, long examDate) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        Intent intent = new Intent(context, ExamAlarmReceiver.class);
        intent.putExtra("exam_subject", subject);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, (int) examId, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, examDate, pendingIntent);
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, examDate, pendingIntent);
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, examDate, pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, examDate, pendingIntent);
        }
    }

    private void cancelExamAlarm(Context context, long examId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, ExamAlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, (int) examId, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        alarmManager.cancel(pendingIntent);
    }
}
