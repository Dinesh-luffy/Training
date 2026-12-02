package com.timetable;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.timetable.dto.TimetableRequest;
import com.timetable.model.*;
import com.timetable.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.DayOfWeek;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TimetableControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BatchRepository batchRepo;

    @Autowired
    private TeacherRepository teacherRepo;

    @Autowired
    private SubjectRepository subjectRepo;

    @Autowired
    private RoomRepository roomRepo;

    @Autowired
    private TimeSlotRepository timeSlotRepo;

    @Autowired
    private TimetableEntryRepository entryRepo;

    @Test
    void homePageAndSeedDataLoadSuccessfully() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ChronoFlow")));

        assertThat(batchRepo.count()).isGreaterThanOrEqualTo(3);
        assertThat(teacherRepo.count()).isGreaterThanOrEqualTo(5);
        assertThat(entryRepo.count()).isGreaterThan(0);
    }

    @Test
    void statsAndCsvExportReturnValidResponses() throws Exception {
        MvcResult statsResult = mockMvc.perform(get("/api/timetable/stats"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(statsResult.getResponse().getContentAsString());
        assertThat(json.get("batchCount").asLong()).isGreaterThanOrEqualTo(3);
        assertThat(json.get("totalSessions").asLong()).isGreaterThan(0);

        mockMvc.perform(get("/api/timetable/export/csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Day,Time Slot,Batch")));
    }

    @Test
    void conflictDetectionRejectsDoubleBookingAndBreakSlot() throws Exception {
        List<TimetableEntry> entries = entryRepo.findAll();
        assertThat(entries).isNotEmpty();
        TimetableEntry existing = entries.get(0);

        // Attempt to double-book the exact same teacher, batch, and room
        TimetableRequest conflictReq = new TimetableRequest();
        conflictReq.setDayOfWeek(existing.getDayOfWeek());
        conflictReq.setTimeSlotId(existing.getTimeSlot().getId());
        conflictReq.setBatchId(existing.getBatch().getId());
        conflictReq.setSubjectId(existing.getSubject().getId());
        conflictReq.setTeacherId(existing.getTeacher().getId());
        conflictReq.setRoomId(existing.getRoom().getId());

        mockMvc.perform(post("/api/timetable/check-conflicts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(conflictReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.conflicts").isNotEmpty());

        mockMvc.perform(post("/api/timetable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(conflictReq)))
                .andExpect(status().isConflict());

        // Attempt to schedule during break slot
        TimeSlot breakSlot = timeSlotRepo.findAllByOrderBySlotOrderAsc().stream()
                .filter(TimeSlot::isBreak)
                .findFirst()
                .orElseThrow();

        TimetableRequest breakReq = new TimetableRequest();
        breakReq.setDayOfWeek(DayOfWeek.MONDAY);
        breakReq.setTimeSlotId(breakSlot.getId());
        breakReq.setBatchId(batchRepo.findAll().get(0).getId());
        breakReq.setSubjectId(subjectRepo.findAll().get(0).getId());
        breakReq.setTeacherId(teacherRepo.findAll().get(0).getId());
        breakReq.setRoomId(roomRepo.findAll().get(0).getId());

        mockMvc.perform(post("/api/timetable")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(breakReq)))
                .andExpect(status().isConflict());
    }
}
