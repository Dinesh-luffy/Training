package com.timetable.dto;

import java.util.ArrayList;
import java.util.List;

public class AutoScheduleResult {

    private int scheduledCount;
    private int unscheduledCount;
    private String message;
    private List<String> details = new ArrayList<>();

    public AutoScheduleResult() {
    }

    public AutoScheduleResult(int scheduledCount, int unscheduledCount, String message, List<String> details) {
        this.scheduledCount = scheduledCount;
        this.unscheduledCount = unscheduledCount;
        this.message = message;
        this.details = details;
    }

    public int getScheduledCount() {
        return scheduledCount;
    }

    public void setScheduledCount(int scheduledCount) {
        this.scheduledCount = scheduledCount;
    }

    public int getUnscheduledCount() {
        return unscheduledCount;
    }

    public void setUnscheduledCount(int unscheduledCount) {
        this.unscheduledCount = unscheduledCount;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<String> getDetails() {
        return details;
    }

    public void setDetails(List<String> details) {
        this.details = details;
    }
}
