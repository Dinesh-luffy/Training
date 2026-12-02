package com.timetable.repository;

import com.timetable.model.CourseAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseAllocationRepository extends JpaRepository<CourseAllocation, Long> {
    List<CourseAllocation> findByBatchId(Long batchId);
    void deleteByBatchId(Long batchId);
    void deleteBySubjectId(Long subjectId);
    void deleteByTeacherId(Long teacherId);
}
