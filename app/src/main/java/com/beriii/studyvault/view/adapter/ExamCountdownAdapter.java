package com.beriii.studyvault.view.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.entity.ExamCountdown;
import com.beriii.studyvault.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class ExamCountdownAdapter extends RecyclerView.Adapter<ExamCountdownAdapter.ExamViewHolder>{

    private final Context context;
    private List<ExamCountdown> exams = new ArrayList<>();
    private final OnExamClickListener listener;

    public interface OnExamClickListener {
        void onExamLongClick(ExamCountdown exam);
    }

    public ExamCountdownAdapter(Context context, OnExamClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setExams(List<ExamCountdown> exams) {
        this.exams = exams != null ? exams : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExamCountdownAdapter.ExamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_exam_countdown, parent, false);
        return new ExamViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExamCountdownAdapter.ExamViewHolder holder, int position) {
        ExamCountdown exam = exams.get(position);
        holder.tvSubject.setText(exam.getSubject());
        holder.tvDate.setText(DateUtils.formatDateTime(exam.getExamDate()));

        int daysLeft = exam.getDaysRemaining();
        if (daysLeft >= 0) {
            holder.tvDaysLeft.setText(daysLeft + "d");
        } else {
            holder.tvDaysLeft.setText("Passed");
        }

        holder.itemView.setOnLongClickListener(v -> {
            listener.onExamLongClick(exam);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return exams.size();
    }

    static class ExamViewHolder extends RecyclerView.ViewHolder {
        TextView tvSubject, tvDate, tvDaysLeft;

        ExamViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSubject = itemView.findViewById(R.id.tvSubject);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvDaysLeft = itemView.findViewById(R.id.tvDaysLeft);
        }
    }
}
