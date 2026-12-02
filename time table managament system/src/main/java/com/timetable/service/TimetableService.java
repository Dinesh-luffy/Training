package com.timetable.service;

import com.timetable.dto.AutoScheduleResult;
import com.timetable.dto.ConflictCheckResult;
import com.timetable.dto.DashboardStats;
import com.timetable.dto.TimetableRequest;
import com.timetable.exception.ConflictException;
import com.timetable.exception.ResourceNotFoundException;
import com.timetable.model.*;
import com.timetable.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TimetableService {

    private static final List<DayOfWeek> TEACHING_DAYS = List.of(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
    );

    private final TimetableEntryRepository entryRepo;
    private final BatchRepository batchRepo;
    private final SubjectRepository subjectRepo;
    private final TeacherRepository teacherRepo;
    private final RoomRepository roomRepo;
    private final TimeSlotRepository timeSlotRepo;
    private final CourseAllocationRepository allocationRepo;

    public TimetableService(
            TimetableEntryRepository entryRepo,
            BatchRepository batchRepo,
            SubjectRepository subjectRepo,
            TeacherRepository teacherRepo,
            RoomRepository roomRepo,
            TimeSlotRepository timeSlotRepo,
            CourseAllocationRepository allocationRepo) {
        this.entryRepo = entryRepo;
        this.batchRepo = batchRepo;
        this.subjectRepo = subjectRepo;
        this.teacherRepo = teacherRepo;
        this.roomRepo = roomRepo;
        this.timeSlotRepo = timeSlotRepo;
        this.allocationRepo = allocationRepo;
    }

    public List<TimetableEntry> getEntries(Long batchId, Long teacherId, Long roomId) {
        if (batchId != null) {
            return entryRepo.findByBatchId(batchId);
        }
        if (teacherId != null) {
            return entryRepo.findByTeacherId(teacherId);
        }
        if (roomId != null) {
            return entryRepo.findByRoomId(roomId);
        }
        return entryRepo.findAll();
    }

    public ConflictCheckResult checkConflicts(TimetableRequest req, Long excludeEntryId) {
        TimeSlot slot = findTimeSlot(req.getTimeSlotId());
        Batch batch = findBatch(req.getBatchId());
        Subject subject = findSubject(req.getSubjectId());
        Teacher teacher = findTeacher(req.getTeacherId());
        Room room = findRoom(req.getRoomId());

        return evaluateConflicts(req.getDayOfWeek(), slot, batch, subject, teacher, room, excludeEntryId);
    }

    private ConflictCheckResult evaluateConflicts(
            DayOfWeek day,
            TimeSlot slot,
            Batch batch,
            Subject subject,
            Teacher teacher,
            Room room,
            Long excludeEntryId) {
        List<String> conflicts = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (slot.isBreak()) {
            conflicts.add("Cannot schedule a session during break slot (" + slot.getLabel() + ").");
        }

        List<TimetableEntry> concurrent = entryRepo.findByDayOfWeekAndTimeSlotId(day, slot.getId());
        for (TimetableEntry existing : concurrent) {
            if (excludeEntryId != null && Objects.equals(existing.getId(), excludeEntryId)) {
                continue;
            }
            if (Objects.equals(existing.getBatch().getId(), batch.getId())) {
                conflicts.add("Batch " + batch.getName() + " already has "
                        + existing.getSubject().getCode() + " at this time.");
            }
            if (Objects.equals(existing.getTeacher().getId(), teacher.getId())) {
                conflicts.add("Teacher " + teacher.getName() + " is already teaching "
                        + existing.getBatch().getName() + " (" + existing.getSubject().getCode() + ") at this time.");
            }
            if (Objects.equals(existing.getRoom().getId(), room.getId())) {
                conflicts.add("Room " + room.getName() + " is already occupied by "
                        + existing.getBatch().getName() + " at this time.");
            }
        }

        if (room.getCapacity() < batch.getStudentCount()) {
            warnings.add("Room " + room.getName() + " capacity (" + room.getCapacity()
                    + ") is smaller than batch size (" + batch.getStudentCount() + ").");
        }
        if (subject.isRequiresLab() && room.getRoomType() != Room.RoomType.LAB) {
            warnings.add("Subject " + subject.getCode() + " requires a Lab room, but "
                    + room.getName() + " is " + room.getRoomType() + ".");
        }

        List<TimetableEntry> teacherEntries = entryRepo.findByTeacherId(teacher.getId());
        long teacherHours = teacherEntries.stream()
                .filter(e -> excludeEntryId == null || !Objects.equals(e.getId(), excludeEntryId))
                .count();
        if (teacherHours + 1 > teacher.getMaxWeeklyHours()) {
            warnings.add("Teacher " + teacher.getName() + " will exceed max weekly hours ("
                    + (teacherHours + 1) + "/" + teacher.getMaxWeeklyHours() + ").");
        }

        return new ConflictCheckResult(conflicts.isEmpty(), conflicts, warnings);
    }

    @Transactional
    public TimetableEntry saveEntry(TimetableRequest req, Long id) {
        TimeSlot slot = findTimeSlot(req.getTimeSlotId());
        Batch batch = findBatch(req.getBatchId());
        Subject subject = findSubject(req.getSubjectId());
        Teacher teacher = findTeacher(req.getTeacherId());
        Room room = findRoom(req.getRoomId());

        ConflictCheckResult check = evaluateConflicts(req.getDayOfWeek(), slot, batch, subject, teacher, room, id);
        if (!check.isValid()) {
            throw new ConflictException(String.join(" ", check.getConflicts()), check.getConflicts());
        }

        TimetableEntry entry = (id != null)
                ? entryRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Entry not found: " + id))
                : new TimetableEntry();

        entry.setDayOfWeek(req.getDayOfWeek());
        entry.setTimeSlot(slot);
        entry.setBatch(batch);
        entry.setSubject(subject);
        entry.setTeacher(teacher);
        entry.setRoom(room);
        entry.setNotes(req.getNotes());

        return entryRepo.save(entry);
    }

    @Transactional
    public TimetableEntry moveEntry(Long id, DayOfWeek targetDay, Long targetTimeSlotId) {
        TimetableEntry entry = entryRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found: " + id));
        TimeSlot targetSlot = findTimeSlot(targetTimeSlotId);

        ConflictCheckResult check = evaluateConflicts(
                targetDay, targetSlot, entry.getBatch(), entry.getSubject(),
                entry.getTeacher(), entry.getRoom(), entry.getId());
        if (!check.isValid()) {
            throw new ConflictException(String.join(" ", check.getConflicts()), check.getConflicts());
        }

        entry.setDayOfWeek(targetDay);
        entry.setTimeSlot(targetSlot);
        return entryRepo.save(entry);
    }

    @Transactional
    public void deleteEntry(Long id) {
        if (!entryRepo.existsById(id)) {
            throw new ResourceNotFoundException("Timetable entry not found: " + id);
        }
        entryRepo.deleteById(id);
    }

    @Transactional
    public AutoScheduleResult autoGenerate(Long batchId, boolean clearExisting) {
        List<CourseAllocation> allocations = (batchId != null)
                ? allocationRepo.findByBatchId(batchId)
                : allocationRepo.findAll();

        if (allocations.isEmpty()) {
            return new AutoScheduleResult(0, 0,
                    "No course allocations found. Add curriculum allocations first.",
                    List.of("Add Batch -> Subject -> Teacher allocations in the Allocations tab."));
        }

        if (clearExisting) {
            if (batchId != null) {
                entryRepo.deleteByBatchId(batchId);
            } else {
                entryRepo.deleteAll();
            }
            entryRepo.flush();
        }

        List<TimeSlot> teachingSlots = timeSlotRepo.findAllByOrderBySlotOrderAsc().stream()
                .filter(s -> !s.isBreak())
                .toList();
        List<Room> allRooms = roomRepo.findAll();

        if (teachingSlots.isEmpty() || allRooms.isEmpty()) {
            return new AutoScheduleResult(0, 0,
                    "Cannot auto-schedule without teaching time slots and rooms.",
                    List.of());
        }

        List<TimetableEntry> existingEntries = new ArrayList<>(entryRepo.findAll());
        int scheduledCount = 0;
        int unscheduledCount = 0;
        List<String> details = new ArrayList<>();

        // Schedule lab courses first (more constrained rooms), then higher-hour courses
        List<CourseAllocation> ordered = allocations.stream()
                .sorted(Comparator
                        .comparing((CourseAllocation a) -> !a.getSubject().isRequiresLab())
                        .thenComparingInt((CourseAllocation a) -> -a.getHoursPerWeek()))
                .toList();

        for (CourseAllocation alloc : ordered) {
            long alreadyScheduled = existingEntries.stream()
                    .filter(e -> Objects.equals(e.getBatch().getId(), alloc.getBatch().getId())
                            && Objects.equals(e.getSubject().getId(), alloc.getSubject().getId()))
                    .count();

            int remaining = Math.max(0, alloc.getHoursPerWeek() - (int) alreadyScheduled);
            if (remaining == 0) {
                continue;
            }

            List<Room> candidateRooms = rankRooms(allRooms, alloc.getSubject(), alloc.getBatch());

            // Spread sessions across days before stacking same subject twice on one day
            for (int h = 0; h < remaining; h++) {
                TimetableEntry placed = tryPlaceSession(alloc, teachingSlots, candidateRooms, existingEntries);
                if (placed != null) {
                    TimetableEntry saved = entryRepo.save(placed);
                    existingEntries.add(saved);
                    scheduledCount++;
                } else {
                    unscheduledCount++;
                    details.add("Could not place " + alloc.getSubject().getCode()
                            + " for " + alloc.getBatch().getName()
                            + " (Teacher: " + alloc.getTeacher().getName() + ").");
                }
            }
        }

        String msg = String.format("Auto-scheduler placed %d session(s)%s.",
                scheduledCount,
                unscheduledCount > 0 ? " (" + unscheduledCount + " could not fit without conflict)" : " with 0 conflicts");
        return new AutoScheduleResult(scheduledCount, unscheduledCount, msg, details);
    }

    private List<Room> rankRooms(List<Room> rooms, Subject subject, Batch batch) {
        return rooms.stream()
                .filter(r -> r.getCapacity() >= batch.getStudentCount())
                .sorted(Comparator
                        .comparing((Room r) -> subject.isRequiresLab()
                                ? (r.getRoomType() == Room.RoomType.LAB ? 0 : 1)
                                : (r.getRoomType() == Room.RoomType.LECTURE ? 0 : 1))
                        .thenComparingInt(Room::getCapacity))
                .toList();
    }

    private TimetableEntry tryPlaceSession(
            CourseAllocation alloc,
            List<TimeSlot> teachingSlots,
            List<Room> candidateRooms,
            List<TimetableEntry> existingEntries) {

        if (candidateRooms.isEmpty()) {
            return null;
        }

        // Order days by fewest sessions of this subject for this batch, and fewest total classes for balance
        List<DayOfWeek> sortedDays = TEACHING_DAYS.stream()
                .sorted(Comparator
                        .comparingLong((DayOfWeek d) -> existingEntries.stream()
                                .filter(e -> e.getDayOfWeek() == d
                                        && Objects.equals(e.getBatch().getId(), alloc.getBatch().getId())
                                        && Objects.equals(e.getSubject().getId(), alloc.getSubject().getId()))
                                .count())
                        .thenComparingLong((DayOfWeek d) -> existingEntries.stream()
                                .filter(e -> e.getDayOfWeek() == d
                                        && Objects.equals(e.getBatch().getId(), alloc.getBatch().getId()))
                                .count()))
                .toList();

        for (DayOfWeek day : sortedDays) {
            for (TimeSlot slot : teachingSlots) {
                boolean batchBusy = isBatchBusy(existingEntries, day, slot.getId(), alloc.getBatch().getId());
                boolean teacherBusy = isTeacherBusy(existingEntries, day, slot.getId(), alloc.getTeacher().getId());
                if (batchBusy || teacherBusy) {
                    continue;
                }
                for (Room room : candidateRooms) {
                    if (!isRoomBusy(existingEntries, day, slot.getId(), room.getId())) {
                        return new TimetableEntry(
                                day, slot, alloc.getBatch(), alloc.getSubject(),
                                alloc.getTeacher(), room, "Auto-scheduled"
                        );
                    }
                }
            }
        }
        return null;
    }

    private boolean isBatchBusy(List<TimetableEntry> entries, DayOfWeek day, Long slotId, Long batchId) {
        return entries.stream().anyMatch(e -> e.getDayOfWeek() == day
                && Objects.equals(e.getTimeSlot().getId(), slotId)
                && Objects.equals(e.getBatch().getId(), batchId));
    }

    private boolean isTeacherBusy(List<TimetableEntry> entries, DayOfWeek day, Long slotId, Long teacherId) {
        return entries.stream().anyMatch(e -> e.getDayOfWeek() == day
                && Objects.equals(e.getTimeSlot().getId(), slotId)
                && Objects.equals(e.getTeacher().getId(), teacherId));
    }

    private boolean isRoomBusy(List<TimetableEntry> entries, DayOfWeek day, Long slotId, Long roomId) {
        return entries.stream().anyMatch(e -> e.getDayOfWeek() == day
                && Objects.equals(e.getTimeSlot().getId(), slotId)
                && Objects.equals(e.getRoom().getId(), roomId));
    }

    public DashboardStats getDashboardStats() {
        DashboardStats stats = new DashboardStats();
        stats.setBatchCount(batchRepo.count());
        stats.setTeacherCount(teacherRepo.count());
        stats.setSubjectCount(subjectRepo.count());
        stats.setRoomCount(roomRepo.count());

        List<TimetableEntry> allEntries = entryRepo.findAll();
        stats.setTotalSessions(allEntries.size());

        long teachingSlotCount = timeSlotRepo.findAllByOrderBySlotOrderAsc().stream()
                .filter(s -> !s.isBreak())
                .count();
        long totalCapacitySlots = stats.getRoomCount() * teachingSlotCount * TEACHING_DAYS.size();
        double utilization = totalCapacitySlots > 0
                ? Math.round((allEntries.size() * 1000.0) / totalCapacitySlots) / 10.0
                : 0.0;
        stats.setRoomUtilizationPercent(utilization);

        Map<Long, Long> hoursByTeacher = allEntries.stream()
                .collect(Collectors.groupingBy(e -> e.getTeacher().getId(), Collectors.counting()));

        List<Map<String, Object>> workloads = teacherRepo.findAll().stream()
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    long assigned = hoursByTeacher.getOrDefault(t.getId(), 0L);
                    m.put("teacherId", t.getId());
                    m.put("name", t.getName());
                    m.put("department", t.getDepartment());
                    m.put("assignedHours", assigned);
                    m.put("maxWeeklyHours", t.getMaxWeeklyHours());
                    return m;
                })
                .toList();
        stats.setTeacherWorkloads(workloads);
        return stats;
    }

    public String exportCsv(Long batchId, Long teacherId, Long roomId) {
        List<TimetableEntry> entries = getEntries(batchId, teacherId, roomId).stream()
                .sorted(Comparator
                        .comparing((TimetableEntry e) -> e.getDayOfWeek().getValue())
                        .thenComparingInt(e -> e.getTimeSlot().getSlotOrder()))
                .toList();

        StringBuilder sb = new StringBuilder();
        sb.append("Day,Time Slot,Batch,Subject Code,Subject Name,Teacher,Room,Notes\n");
        for (TimetableEntry e : entries) {
            sb.append(csvEscape(e.getDayOfWeek().name())).append(',')
              .append(csvEscape(e.getTimeSlot().getLabel())).append(',')
              .append(csvEscape(e.getBatch().getName())).append(',')
              .append(csvEscape(e.getSubject().getCode())).append(',')
              .append(csvEscape(e.getSubject().getName())).append(',')
              .append(csvEscape(e.getTeacher().getName())).append(',')
              .append(csvEscape(e.getRoom().getName())).append(',')
              .append(csvEscape(e.getNotes() == null ? "" : e.getNotes()))
              .append('\n');
        }
        return sb.toString();
    }

    private String csvEscape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private TimeSlot findTimeSlot(Long id) {
        return timeSlotRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("TimeSlot not found: " + id));
    }

    private Batch findBatch(Long id) {
        return batchRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Batch not found: " + id));
    }

    private Subject findSubject(Long id) {
        return subjectRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject not found: " + id));
    }

    private Teacher findTeacher(Long id) {
        return teacherRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Teacher not found: " + id));
    }

    private Room findRoom(Long id) {
        return roomRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found: " + id));
    }
}
