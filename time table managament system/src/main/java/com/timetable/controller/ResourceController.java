package com.timetable.controller;

import com.timetable.dto.CourseAllocationRequest;
import com.timetable.exception.ResourceNotFoundException;
import com.timetable.model.*;
import com.timetable.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ResourceController {

    private final BatchRepository batchRepo;
    private final TeacherRepository teacherRepo;
    private final SubjectRepository subjectRepo;
    private final RoomRepository roomRepo;
    private final TimeSlotRepository timeSlotRepo;
    private final CourseAllocationRepository allocationRepo;
    private final TimetableEntryRepository entryRepo;

    public ResourceController(
            BatchRepository batchRepo,
            TeacherRepository teacherRepo,
            SubjectRepository subjectRepo,
            RoomRepository roomRepo,
            TimeSlotRepository timeSlotRepo,
            CourseAllocationRepository allocationRepo,
            TimetableEntryRepository entryRepo) {
        this.batchRepo = batchRepo;
        this.teacherRepo = teacherRepo;
        this.subjectRepo = subjectRepo;
        this.roomRepo = roomRepo;
        this.timeSlotRepo = timeSlotRepo;
        this.allocationRepo = allocationRepo;
        this.entryRepo = entryRepo;
    }

    // --- Batches ---
    @GetMapping("/batches")
    public List<Batch> listBatches() {
        return batchRepo.findAll();
    }

    @PostMapping("/batches")
    @ResponseStatus(HttpStatus.CREATED)
    public Batch createBatch(@Valid @RequestBody Batch batch) {
        batch.setId(null);
        return batchRepo.save(batch);
    }

    @PutMapping("/batches/{id}")
    public Batch updateBatch(@PathVariable Long id, @Valid @RequestBody Batch req) {
        Batch b = batchRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + id));
        b.setName(req.getName());
        b.setDepartment(req.getDepartment());
        b.setSemester(req.getSemester());
        b.setStudentCount(req.getStudentCount());
        return batchRepo.save(b);
    }

    @DeleteMapping("/batches/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBatch(@PathVariable Long id) {
        entryRepo.deleteByBatchId(id);
        allocationRepo.deleteByBatchId(id);
        batchRepo.deleteById(id);
    }

    // --- Teachers ---
    @GetMapping("/teachers")
    public List<Teacher> listTeachers() {
        return teacherRepo.findAll();
    }

    @PostMapping("/teachers")
    @ResponseStatus(HttpStatus.CREATED)
    public Teacher createTeacher(@Valid @RequestBody Teacher teacher) {
        teacher.setId(null);
        return teacherRepo.save(teacher);
    }

    @PutMapping("/teachers/{id}")
    public Teacher updateTeacher(@PathVariable Long id, @Valid @RequestBody Teacher req) {
        Teacher t = teacherRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Teacher not found: " + id));
        t.setName(req.getName());
        t.setEmail(req.getEmail());
        t.setDepartment(req.getDepartment());
        t.setSpecialization(req.getSpecialization());
        t.setMaxWeeklyHours(req.getMaxWeeklyHours());
        return teacherRepo.save(t);
    }

    @DeleteMapping("/teachers/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTeacher(@PathVariable Long id) {
        entryRepo.deleteByTeacherId(id);
        allocationRepo.deleteByTeacherId(id);
        teacherRepo.deleteById(id);
    }

    // --- Subjects ---
    @GetMapping("/subjects")
    public List<Subject> listSubjects() {
        return subjectRepo.findAll();
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public Subject createSubject(@Valid @RequestBody Subject subject) {
        subject.setId(null);
        return subjectRepo.save(subject);
    }

    @PutMapping("/subjects/{id}")
    public Subject updateSubject(@PathVariable Long id, @Valid @RequestBody Subject req) {
        Subject s = subjectRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject not found: " + id));
        s.setCode(req.getCode());
        s.setName(req.getName());
        s.setDepartment(req.getDepartment());
        s.setWeeklyHours(req.getWeeklyHours());
        s.setRequiresLab(req.isRequiresLab());
        s.setColor(req.getColor());
        return subjectRepo.save(s);
    }

    @DeleteMapping("/subjects/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable Long id) {
        entryRepo.deleteBySubjectId(id);
        allocationRepo.deleteBySubjectId(id);
        subjectRepo.deleteById(id);
    }

    // --- Rooms ---
    @GetMapping("/rooms")
    public List<Room> listRooms() {
        return roomRepo.findAll();
    }

    @PostMapping("/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    public Room createRoom(@Valid @RequestBody Room room) {
        room.setId(null);
        return roomRepo.save(room);
    }

    @PutMapping("/rooms/{id}")
    public Room updateRoom(@PathVariable Long id, @Valid @RequestBody Room req) {
        Room r = roomRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found: " + id));
        r.setName(req.getName());
        r.setBuilding(req.getBuilding());
        r.setCapacity(req.getCapacity());
        r.setRoomType(req.getRoomType());
        return roomRepo.save(r);
    }

    @DeleteMapping("/rooms/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@PathVariable Long id) {
        entryRepo.deleteByRoomId(id);
        roomRepo.deleteById(id);
    }

    // --- Time Slots ---
    @GetMapping("/timeslots")
    public List<TimeSlot> listTimeSlots() {
        return timeSlotRepo.findAllByOrderBySlotOrderAsc();
    }

    @PostMapping("/timeslots")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeSlot createTimeSlot(@Valid @RequestBody TimeSlot slot) {
        slot.setId(null);
        if (slot.getStartTime() != null && slot.getEndTime() != null
                && !slot.getEndTime().isAfter(slot.getStartTime())) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        return timeSlotRepo.save(slot);
    }

    @PutMapping("/timeslots/{id}")
    public TimeSlot updateTimeSlot(@PathVariable Long id, @Valid @RequestBody TimeSlot req) {
        TimeSlot s = timeSlotRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("TimeSlot not found: " + id));
        if (req.getStartTime() != null && req.getEndTime() != null
                && !req.getEndTime().isAfter(req.getStartTime())) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        s.setSlotOrder(req.getSlotOrder());
        s.setLabel(req.getLabel());
        s.setStartTime(req.getStartTime());
        s.setEndTime(req.getEndTime());
        s.setBreak(req.isBreak());
        return timeSlotRepo.save(s);
    }

    @DeleteMapping("/timeslots/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTimeSlot(@PathVariable Long id) {
        entryRepo.deleteByTimeSlotId(id);
        timeSlotRepo.deleteById(id);
    }

    // --- Course Allocations ---
    @GetMapping("/allocations")
    public List<CourseAllocation> listAllocations(@RequestParam(required = false) Long batchId) {
        return batchId != null ? allocationRepo.findByBatchId(batchId) : allocationRepo.findAll();
    }

    @PostMapping("/allocations")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseAllocation createAllocation(@Valid @RequestBody CourseAllocationRequest req) {
        Batch batch = batchRepo.findById(req.getBatchId())
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + req.getBatchId()));
        Subject subject = subjectRepo.findById(req.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found: " + req.getSubjectId()));
        Teacher teacher = teacherRepo.findById(req.getTeacherId())
                .orElseThrow(() -> new ResourceNotFoundException("Teacher not found: " + req.getTeacherId()));

        CourseAllocation allocation = new CourseAllocation(batch, subject, teacher, req.getHoursPerWeek());
        return allocationRepo.save(allocation);
    }

    @DeleteMapping("/allocations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAllocation(@PathVariable Long id) {
        allocationRepo.deleteById(id);
    }
}
