package com.beriii.studyvault.view.fragment;

import android.content.Context;
import android.content.DialogInterface;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.beriii.studyvault.R;
import com.beriii.studyvault.utils.AttachmentFileManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.util.Locale;

public class VoiceRecorderBottomSheet extends BottomSheetDialogFragment {

    public interface Listener {
        void onRecordingSaved(String absolutePath, long durationMs);
    }

    private MediaRecorder recorder;
    private File outputFile;
    private long recordingStartMs;
    private long committedDurationMs;
    private boolean isRecording;
    private boolean hasRecorded;

    private TextView tvTimer;
    private TextView tvStatus;
    private ImageButton btnRecord;
    private MaterialButton btnSave;
    private MaterialButton btnCancel;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private Listener listener;

    public void setListener(Listener listener) { this.listener = listener; }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_voice_recorder, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvTimer = view.findViewById(R.id.tvTimer);
        tvStatus = view.findViewById(R.id.tvStatus);
        btnRecord = view.findViewById(R.id.btnRecord);
        btnSave = view.findViewById(R.id.btnSave);
        btnCancel = view.findViewById(R.id.btnCancel);

        btnRecord.setOnClickListener(v -> toggleRecording());
        btnCancel.setOnClickListener(v -> {
            releaseRecorder();
            deleteOutputFile();
            dismissAllowingStateLoss();
        });
        btnSave.setOnClickListener(v -> saveAndDismiss());
    }

    private void toggleRecording() {
        if (isRecording) stopRecording();
        else startRecording();
    }

    private void startRecording() {
        Context ctx = requireContext();
        try {
            AttachmentFileManager fm = new AttachmentFileManager(ctx);
            outputFile = fm.createEmptyAttachmentFile(
                    AttachmentFileManager.SUBDIR_AUDIO, "m4a");
            recorder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ? new MediaRecorder(ctx)
                    : new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioEncodingBitRate(96_000);
            recorder.setAudioSamplingRate(44_100);
            recorder.setOutputFile(outputFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            recordingStartMs = SystemClock.elapsedRealtime();
            isRecording = true;
            tvStatus.setText("Recording…");
            uiHandler.post(tickTimer);
        } catch (Exception e) {
            Toast.makeText(ctx, "Could not start recording: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
            releaseRecorder();
            deleteOutputFile();
        }
    }

    private void stopRecording() {
        uiHandler.removeCallbacks(tickTimer);
        try {
            if (recorder != null) {
                recorder.stop();
            }
            committedDurationMs = SystemClock.elapsedRealtime() - recordingStartMs;
            hasRecorded = true;
            btnSave.setEnabled(true);
            tvStatus.setText("Ready to save");
        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    "Recording too short", Toast.LENGTH_SHORT).show();
            deleteOutputFile();
            hasRecorded = false;
            btnSave.setEnabled(false);
            tvStatus.setText("Tap the mic to start");
            committedDurationMs = 0;
        } finally {
            releaseRecorder();
            isRecording = false;
        }
    }

    private final Runnable tickTimer = new Runnable() {
        @Override public void run() {
            if (!isRecording) return;
            long elapsed = SystemClock.elapsedRealtime() - recordingStartMs;
            long sec = elapsed / 1000;
            tvTimer.setText(String.format(Locale.US, "%d:%02d", sec / 60, sec % 60));
            uiHandler.postDelayed(this, 500);
        }
    };

    private void saveAndDismiss() {
        if (!hasRecorded || outputFile == null || !outputFile.exists()) {
            Toast.makeText(requireContext(), "No recording yet", Toast.LENGTH_SHORT).show();
            return;
        }
        if (listener != null) {
            listener.onRecordingSaved(outputFile.getAbsolutePath(), committedDurationMs);
        }
        outputFile = null;
        dismissAllowingStateLoss();
    }

    private void releaseRecorder() {
        if (recorder != null) {
            try {
                recorder.reset();
                recorder.release();
            } catch (Exception ignored) { }
            recorder = null;
        }
    }

    private void deleteOutputFile() {
        if (outputFile != null && outputFile.exists()) {
            outputFile.delete();
        }
        outputFile = null;
        hasRecorded = false;
    }

    @Override
    public void onStop() {
        super.onStop();
        if (isRecording) {
            try { if (recorder != null) recorder.stop(); } catch (Exception ignored) {}
            isRecording = false;
        }
        releaseRecorder();
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        uiHandler.removeCallbacks(tickTimer);
        releaseRecorder();
        if (outputFile != null && outputFile.exists()) outputFile.delete();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        uiHandler.removeCallbacks(tickTimer);
    }
}
