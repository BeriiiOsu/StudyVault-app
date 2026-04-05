package com.beriii.studyvault.view.fragment;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.controller.ExamCountdownController;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.ExamCountdown;
import com.beriii.studyvault.service.PomodoroService;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.adapter.ExamCountdownAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PomodoroFragment extends Fragment
        implements PomodoroService.PomodoroListener, ExamCountdownController.ExamCountdownView {

    private ExamCountdownController examController;

    private TextView tvSessionType, tvTimer, tvSessionsToday, tvNoExams;
    private MaterialButton btnStartPause, btnReset, btnSkip, btnStopAlarm;
    private CircularProgressIndicator circularProgress;
    private RecyclerView recyclerViewExams;
    private ExamCountdownAdapter examAdapter;

    private PomodoroService pomodoroService;
    private boolean serviceBound = false;

    private ActivityResultLauncher<String> notifPermissionLauncher;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            PomodoroService.PomodoroBinder pomodoroBinder = (PomodoroService.PomodoroBinder) binder;
            pomodoroService = pomodoroBinder.getService();
            serviceBound = true;
            pomodoroService.setListener(PomodoroFragment.this);
            syncUiWithService();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
            pomodoroService = null;
        }
    };

    public PomodoroFragment() {}

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        notifPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_pomodoro, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ThemeManager.applyFont(getActivity(), PrefManager.getInstance().getFontStyle());
        Database db = Database.getInstance(requireContext());
        examController = new ExamCountdownController(db);
        examController.attachView(this);
        examController.setContext(requireContext());

        tvSessionType = view.findViewById(R.id.tvSessionType);
        tvTimer = view.findViewById(R.id.tvTimer);
        tvSessionsToday = view.findViewById(R.id.tvSessionsToday);
        tvNoExams = view.findViewById(R.id.tvNoExams);
        btnStartPause = view.findViewById(R.id.btnStartPause);
        btnReset = view.findViewById(R.id.btnReset);
        btnSkip = view.findViewById(R.id.btnSkip);
        btnStopAlarm = view.findViewById(R.id.btnStopAlarm);
        circularProgress = view.findViewById(R.id.circularProgress);
        recyclerViewExams = view.findViewById(R.id.recyclerViewExams);

        examAdapter = new ExamCountdownAdapter(requireContext(), exam -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete Exam")
                    .setMessage("Remove " + exam.getSubject() + "?")
                    .setPositiveButton("Delete", (d, w) -> examController.deleteCountdown(exam.getId()))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        recyclerViewExams.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerViewExams.setAdapter(examAdapter);

        btnStartPause.setOnClickListener(v -> {
            requestNotificationPermission();
            if (!serviceBound) {
                startAndBindService();
                return;
            }
            PomodoroService.State state = pomodoroService.getState();
            if (state == PomodoroService.State.WORK_RUNNING || state == PomodoroService.State.BREAK_RUNNING) {
                pomodoroService.pause();
            } else {
                if (state == PomodoroService.State.IDLE) {
                    ensureServiceStarted();
                }
                pomodoroService.start();
            }
        });

        btnReset.setOnClickListener(v -> {
            if (serviceBound) pomodoroService.reset();
            int workDuration = PrefManager.getInstance().getWorkDuration();
            tvTimer.setText(String.format(Locale.getDefault(), "%02d:00", workDuration));
            circularProgress.setProgress(100);
            btnStartPause.setText("Start");
            tvSessionType.setText("Work");
        });

        btnSkip.setOnClickListener(v -> {
            if (serviceBound) pomodoroService.skip();
        });

        btnStopAlarm.setOnClickListener(v -> {
            if (serviceBound) pomodoroService.stopAlarm();
        });

        view.findViewById(R.id.btnAddExam).setOnClickListener(v -> showAddExamDialog());

        int workDuration = PrefManager.getInstance().getWorkDuration();
        tvTimer.setText(String.format(Locale.getDefault(), "%02d:00", workDuration));
        circularProgress.setProgress(100);

        examController.loadCountdowns();
    }

    @Override
    public void onStart() {
        super.onStart();
        Intent intent = new Intent(requireContext(), PomodoroService.class);
        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (serviceBound && pomodoroService != null) {
            pomodoroService.setListener(this);
            syncUiWithService();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (serviceBound) {
            if (pomodoroService != null) pomodoroService.setListener(null);
            try {
                requireContext().unbindService(serviceConnection);
            } catch (Exception ignored) {}
            serviceBound = false;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        examController.detachView();
    }


    private void ensureServiceStarted() {
        Intent intent = new Intent(requireContext(), PomodoroService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requireContext().startForegroundService(intent);
        } else {
            requireContext().startService(intent);
        }
    }

    private void startAndBindService() {
        ensureServiceStarted();
        Intent intent = new Intent(requireContext(), PomodoroService.class);
        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    private void syncUiWithService() {
        if (!serviceBound || pomodoroService == null) return;

        PomodoroService.State state = pomodoroService.getState();
        boolean isWork = pomodoroService.isWork();
        long remaining = pomodoroService.getRemainingMillis();
        long total = pomodoroService.getTotalMillis();

        onStateChanged(state, isWork);
        onTick(remaining);
        onAlarmStateChanged(pomodoroService.isAlarmPlaying());
        pomodoroService.loadTodaySessions();

        if (total > 0) {
            int progress = (int) ((remaining * 100) / total);
            circularProgress.setProgress(progress);
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }


    @Override
    public void onTick(long millisRemaining) {
        if (!isAdded() || getView() == null) return;
        long minutes = millisRemaining / 60000;
        long seconds = (millisRemaining % 60000) / 1000;
        tvTimer.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));

        if (serviceBound && pomodoroService != null) {
            long total = pomodoroService.getTotalMillis();
            if (total > 0) {
                int progress = (int) ((millisRemaining * 100) / total);
                circularProgress.setProgress(progress);
            }
        }
    }

    @Override
    public void onStateChanged(PomodoroService.State state, boolean isWork) {
        if (!isAdded() || getView() == null) return;
        tvSessionType.setText(isWork ? "Work" : "Break");
        switch (state) {
            case IDLE:
                btnStartPause.setText("Start");
                circularProgress.setProgress(100);
                break;
            case WORK_RUNNING:
            case BREAK_RUNNING:
                btnStartPause.setText("Pause");
                break;
            case WORK_PAUSED:
            case BREAK_PAUSED:
                btnStartPause.setText("Resume");
                break;
        }
    }

    @Override
    public void onSessionComplete(boolean wasWork) {
        if (!isAdded()) return;
        if (wasWork) {
            Toast.makeText(requireContext(), "Work session complete! Take a break.", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "Break over! Ready to focus?", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onSessionsCountUpdated(int todayCount) {
        if (!isAdded() || getView() == null) return;
        tvSessionsToday.setText(String.format("Sessions Today: %d", todayCount));
    }

    @Override
    public void onAlarmStateChanged(boolean isPlaying) {
        if (!isAdded() || getView() == null) return;
        btnStopAlarm.setVisibility(isPlaying ? View.VISIBLE : View.GONE);
    }


    private void showAddExamDialog() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(64, 32, 64, 0);

        TextInputLayout tilSubject = new TextInputLayout(requireContext(),
                null, com.google.android.material.R.attr.textInputOutlinedStyle);
        tilSubject.setHint("Subject name");
        TextInputEditText etSubject = new TextInputEditText(tilSubject.getContext());
        tilSubject.addView(etSubject);
        container.addView(tilSubject);

        final long[] selectedDate = {0};
        final int[] selectedHour = {-1};
        final int[] selectedMinute = {-1};

        MaterialButton btnDate = new MaterialButton(requireContext(),
                null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnDate.setText("Pick Date");
        btnDate.setIconResource(R.drawable.ic_timer);
        container.addView(btnDate);

        MaterialButton btnTime = new MaterialButton(requireContext(),
                null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnTime.setText("Pick Time (Optional)");
        container.addView(btnTime);

        btnDate.setOnClickListener(v -> {
            MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Select Exam Date")
                    .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                    .build();
            datePicker.addOnPositiveButtonClickListener(selection -> {
                selectedDate[0] = selection;
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
                btnDate.setText(sdf.format(new Date(selection)));
            });
            datePicker.show(getParentFragmentManager(), "examDatePicker");
        });

        btnTime.setOnClickListener(v -> {
            MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_12H)
                    .setTitleText("Select Exam Time (Optional)")
                    .build();
            timePicker.addOnPositiveButtonClickListener(dialog -> {
                selectedHour[0] = timePicker.getHour();
                selectedMinute[0] = timePicker.getMinute();
                String amPm = selectedHour[0] >= 12 ? "PM" : "AM";
                int displayHour = selectedHour[0] % 12;
                if (displayHour == 0) displayHour = 12;
                btnTime.setText(String.format(Locale.getDefault(), "%d:%02d %s", displayHour, selectedMinute[0], amPm));
            });
            timePicker.show(getParentFragmentManager(), "examTimePicker");
        });

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Exam Countdown")
                .setView(container)
                .setPositiveButton("Create", (d, w) -> {
                    String subject = etSubject.getText() != null ? etSubject.getText().toString().trim() : "";
                    if (!subject.isEmpty() && selectedDate[0] > 0) {
                        Calendar cal = Calendar.getInstance();
                        cal.setTimeInMillis(selectedDate[0]);
                        if (selectedHour[0] >= 0 && selectedMinute[0] >= 0) {
                            cal.set(Calendar.HOUR_OF_DAY, selectedHour[0]);
                            cal.set(Calendar.MINUTE, selectedMinute[0]);
                            cal.set(Calendar.SECOND, 0);
                        } else {
                            cal.set(Calendar.HOUR_OF_DAY, 8);
                            cal.set(Calendar.MINUTE, 0);
                            cal.set(Calendar.SECOND, 0);
                        }

                        ExamCountdown exam = new ExamCountdown();
                        exam.setSubject(subject);
                        exam.setExamDate(cal.getTimeInMillis());
                        examController.saveCountdown(exam);
                    } else {
                        Toast.makeText(requireContext(), "Please fill in all required fields", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }


    @Override
    public void onCountdownsLoaded(List<ExamCountdown> countdowns) {
        examAdapter.setExams(countdowns);
        tvNoExams.setVisibility(countdowns.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onCountdownSaved(long id) {
        examController.loadCountdowns();
    }

    @Override
    public void onCountdownDeleted() {
        examController.loadCountdowns();
    }
}