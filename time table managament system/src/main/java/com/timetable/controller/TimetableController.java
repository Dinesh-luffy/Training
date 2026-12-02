package com.timetable.controller;

import com.timetable.dto.AutoScheduleResult;
import com.timetable.dto.ConflictCheckResult;
import com.timetable.dto.DashboardStats;
import com.timetable.dto.TimetableRequest;
import com.timetable.model.TimetableEntry;
import com.timetable.repository.TimetableEntryRepository;
import com.timetable.service.TimetableService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/timetable")
public class TimetableController {

    private final TimetableService timetableService;
    private final TimetableEntryRepository entryRepo;

    public TimetableController(TimetableService timetableService, TimetableEntryRepository entryRepo) {
        this.timetableService = timetableService;
        this.entryRepo = entryRepo;
    }

    @GetMapping
    public List<TimetableEntry> list(
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long roomId) {
        return timetableService.getEntries(batchId, teacherId, roomId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TimetableEntry create(@Valid @RequestBody TimetableRequest request) {
        return timetableService.saveEntry(request, null);
    }

    @PutMapping("/{id}")
    public TimetableEntry update(@PathVariable Long id, @Valid @RequestBody TimetableRequest request) {
        return timetableService.saveEntry(request, id);
    }

    @PatchMapping("/{id}/move")
    public TimetableEntry move(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        DayOfWeek day = DayOfWeek.valueOf(String.valueOf(payload.get("dayOfWeek")));
        Long timeSlotId = Long.valueOf(String.valueOf(payload.get("timeSlotId")));
        return timetableService.moveEntry(id, day, timeSlotId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        timetableService.deleteEntry(id);
    }

    @PostMapping("/check-conflicts")
    public ConflictCheckResult checkConflicts(
            @Valid @RequestBody TimetableRequest request,
            @RequestParam(required = false) Long excludeId) {
        return timetableService.checkConflicts(request, excludeId);
    }

    @PostMapping("/auto-generate")
    public AutoScheduleResult autoGenerate(
            @RequestParam(required = false) Long batchId,
            @RequestParam(defaultValue = "false") boolean clearExisting) {
        return timetableService.autoGenerate(batchId, clearExisting);
    }

    @DeleteMapping("/clear")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@RequestParam(required = false) Long batchId) {
        if (batchId != null) {
            entryRepo.deleteByBatchId(batchId);
        } else {
            entryRepo.deleteAll();
        }
    }

    @GetMapping("/stats")
    public DashboardStats stats() {
        return timetableService.getDashboardStats();
    }

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long roomId) {
        String csv = timetableService.exportCsv(batchId, teacherId, roomId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=timetable.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.getBytes());
    }
}
