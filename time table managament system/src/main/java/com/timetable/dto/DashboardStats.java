package com.timetable.dto;

import java.util.List;
import java.util.Map;

public class DashboardStats {

    private long batchCount;
    private long teacherCount;
    private long subjectCount;
    private long roomCount;
    private long totalSessions;
    private double roomUtilizationPercent;
    private List<Map<String, Object>> teacherWorkloads;

    public long getBatchCount() {
        return batchCount;
    }

    public void setBatchCount(long batchCount) {
        this.batchCount = batchCount;
    }

    public long getTeacherCount() {
        return teacherCount;
    }

    public void setTeacherCount(long teacherCount) {
        this.teacherCount = teacherCount;
    }

    public long getSubjectCount() {
        return subjectCount;
    }

    public void setSubjectCount(long subjectCount) {
        this.subjectCount = subjectCount;
    }

    public long getRoomCount() {
        return roomCount;
    }

    public void setRoomCount(long roomCount) {
        this.roomCount = roomCount;
    }

    public long getTotalSessions() {
        return totalSessions;
    }

    public void setTotalSessions(long totalSessions) {
        this.totalSessions = totalSessions;
    }

    public double getRoomUtilizationPercent() {
        return roomUtilizationPercent;
    }

    public void setRoomUtilizationPercent(double roomUtilizationPercent) {
        this.roomUtilizationPercent = roomUtilizationPercent;
    }

    public List<Map<String, Object>> getTeacherWorkloads() {
        return teacherWorkloads;
    }

    public void setTeacherWorkloads(List<Map<String, Object>> teacherWorkloads) {
        this.teacherWorkloads = teacherWorkloads;
    }
}
