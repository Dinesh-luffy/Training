package com.timetable.repository;

import com.timetable.model.TimetableEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {
    List<TimetableEntry> findByBatchId(Long batchId);
    List<TimetableEntry> findByTeacherId(Long teacherId);
    List<TimetableEntry> findByRoomId(Long roomId);

    List<TimetableEntry> findByDayOfWeekAndTimeSlotId(DayOfWeek dayOfWeek, Long timeSlotId);

    void deleteByBatchId(Long batchId);
    void deleteByTeacherId(Long teacherId);
    void deleteBySubjectId(Long subjectId);
    void deleteByRoomId(Long roomId);
    void deleteByTimeSlotId(Long timeSlotId);
}
