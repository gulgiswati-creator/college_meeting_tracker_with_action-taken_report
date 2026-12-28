package com.college.meetingtracker;

import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MeetingTrackerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void demoUsersSeededWithBcryptSecretaryAndCseAiMlDepartment() {
        assertThat(userRepository.count()).isEqualTo(7);

        User secretary = userRepository.findByEmailIgnoreCase("security@college.com").orElseThrow();
        assertThat(secretary.getRole()).isEqualTo(Role.SECRETARY);
        assertThat(secretary.getName()).isEqualTo("Anupama B Pandit");
        assertThat(passwordEncoder.matches("Anupama@123", secretary.getPassword())).isTrue();

        User hod = userRepository.findByEmailIgnoreCase("hod@college.com").orElseThrow();
        assertThat(hod.getRole()).isEqualTo(Role.HOD);
        assertThat(hod.getDepartment()).isEqualTo("CSE(AI&ML)");
        assertThat(passwordEncoder.matches("Manju@123", hod.getPassword())).isTrue();

        assertThat(userRepository.findAll()).noneMatch(u -> u.getRole().name().equalsIgnoreCase("ADMIN"));
        assertThat(userRepository.findAll()).noneMatch(u -> u.getRole().name().equalsIgnoreCase("SECURITY"));
    }

    @Test
    void invalidLoginReturns401AndUnauthenticatedApiReturns401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "hod@college.com",
                                "password", "WrongPassword"
                        ))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/meetings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void endToEndWorkflowAutoAgendaFreeTextFinalStatusAndRbac() throws Exception {
        MockHttpSession hodSession = loginAs("hod@college.com", "Manju@123");
        MockHttpSession faculty1Session = loginAs("faculty1@college.com", "Aprita@123");
        MockHttpSession faculty2Session = loginAs("faculty2@college.com", "Ranjani@123");
        MockHttpSession principalSession = loginAs("principal@college.com", "Shivkumar@123");
        MockHttpSession secretarySession = loginAs("security@college.com", "Anupama@123");

        User faculty1 = userRepository.findByEmailIgnoreCase("faculty1@college.com").orElseThrow();

        // 1. Validate disallowed meeting type
        mockMvc.perform(post("/api/meetings")
                        .session(hodSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "meetingTitle", "Bad Type Meeting",
                                "meetingType", "Student Council Meeting",
                                "department", "CSE(AI&ML)",
                                "meetingDate", "2026-12-26",
                                "meetingTime", "10:30",
                                "venue", "Seminar Hall"
                        ))))
                .andExpect(status().isBadRequest());

        // 2. Non-HOD cannot create meetings
        String validMeetingBody = objectMapper.writeValueAsString(Map.of(
                "meetingTitle", "NBA Accreditation Review",
                "meetingType", "HOD + Faculty Meeting",
                "department", "CSE(AI&ML)",
                "meetingDate", "2026-12-26",
                "meetingTime", "11:00",
                "venue", "CSE(AI&ML) Seminar Hall",
                "agendas", List.of("NBA Visit Preparation", "Lab Manual Audit")
        ));
        mockMvc.perform(post("/api/meetings").session(faculty1Session)
                        .contentType(MediaType.APPLICATION_JSON).content(validMeetingBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/meetings").session(principalSession)
                        .contentType(MediaType.APPLICATION_JSON).content(validMeetingBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/meetings").session(secretarySession)
                        .contentType(MediaType.APPLICATION_JSON).content(validMeetingBody))
                .andExpect(status().isForbidden());

        // 3. HOD creates meeting with agenda lines -> auto-saved to agenda_items
        MvcResult meetingRes = mockMvc.perform(post("/api/meetings")
                        .session(hodSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validMeetingBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.department").value("CSE(AI&ML)"))
                .andExpect(jsonPath("$.defaultAgenda").value("NBA Visit Preparation"))
                .andExpect(jsonPath("$.createdByName").value("Dr. Manjuprasad B"))
                .andExpect(jsonPath("$.agendaCount").value(2))
                .andReturn();
        long meetingId = objectMapper.readTree(meetingRes.getResponse().getContentAsString()).get("meetingId").asLong();

        // 4. Verify initial agendas auto-fetched from Create Meeting
        MvcResult agendasRes = mockMvc.perform(get("/api/agendas/meeting/" + meetingId)
                        .session(hodSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].agendaTitle").value("NBA Visit Preparation"))
                .andExpect(jsonPath("$[1].agendaTitle").value("Lab Manual Audit"))
                .andReturn();
        long agendaId = objectMapper.readTree(agendasRes.getResponse().getContentAsString()).get(0).get("agendaId").asLong();

        // 5. Assign Task fails cleanly if In-Charge has not been selected yet
        mockMvc.perform(post("/api/actions/assign/" + agendaId).session(hodSession))
                .andExpect(status().isBadRequest());

        // 6. HOD edits the auto-fetched agenda to add Discussion, Action Planned, and In-Charge
        String discussion = "All faculty members must update their course files, lesson plans, CO-PO mapping, attendance records and subject-related documents.";
        String actionPlanned = "Collect and verify all faculty course files, lesson plans, CO-PO mapping and academic records.";
        mockMvc.perform(put("/api/agendas/" + agendaId)
                        .session(hodSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "meetingId", meetingId,
                                "agendaTitle", "NBA Visit Preparation",
                                "discussion", discussion,
                                "actionPlanned", actionPlanned,
                                "inChargeId", faculty1.getUserId()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inChargeName").value("Dr. Aprita Shankar S I"));

        // 7. Non-HOD cannot assign tasks
        mockMvc.perform(post("/api/actions/assign/" + agendaId).session(faculty1Session))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/actions/assign/" + agendaId).session(principalSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/actions/assign/" + agendaId).session(secretarySession))
                .andExpect(status().isForbidden());

        // 8. HOD clicks Assign Task -> exact mapping, blank initial finalStatus (no PENDING/IN PROGRESS/COMPLETED forced)
        MvcResult assignRes = mockMvc.perform(post("/api/actions/assign/" + agendaId)
                        .session(hodSession))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taskDescription").value(discussion))
                .andExpect(jsonPath("$.actionPlanned").value(actionPlanned))
                .andExpect(jsonPath("$.assignedToId").value(faculty1.getUserId()))
                .andExpect(jsonPath("$.assignedToName").value("Dr. Aprita Shankar S I"))
                .andExpect(jsonPath("$.finalStatus").value(""))
                .andReturn();
        long actionId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("actionId").asLong();

        // 9. Duplicate task assignment prevention
        mockMvc.perform(post("/api/actions/assign/" + agendaId).session(hodSession))
                .andExpect(status().isConflict());

        // 10. Faculty 2 cannot see or edit Faculty 1's task
        MvcResult f2Tasks = mockMvc.perform(get("/api/actions").session(faculty2Session))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(f2Tasks.getResponse().getContentAsString()).size()).isEqualTo(0);

        mockMvc.perform(put("/api/actions/" + actionId + "/status")
                        .session(faculty2Session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("finalStatus", "Tampered"))))
                .andExpect(status().isForbidden());

        // 11. Principal & Secretary cannot edit final status
        mockMvc.perform(put("/api/actions/" + actionId + "/status")
                        .session(principalSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("finalStatus", "Nope"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/actions/" + actionId + "/status")
                        .session(secretarySession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("finalStatus", "Nope"))))
                .andExpect(status().isForbidden());

        // 12. Faculty 1 enters free-text Final Status directly
        mockMvc.perform(put("/api/actions/" + actionId + "/status")
                        .session(faculty1Session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "finalStatus", "All 18 course files collected and verified"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalStatus").value("All 18 course files collected and verified"));

        // 13. Editing agenda AFTER assignment syncs discussion/actionPlanned while preserving finalStatus
        String updatedDiscussion = discussion + " Added lab records.";
        mockMvc.perform(put("/api/agendas/" + agendaId)
                        .session(hodSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "meetingId", meetingId,
                                "agendaTitle", "NBA Visit Preparation",
                                "discussion", updatedDiscussion,
                                "actionPlanned", actionPlanned,
                                "inChargeId", faculty1.getUserId()
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/actions/meeting/" + meetingId).session(hodSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].taskDescription").value(updatedDiscussion))
                .andExpect(jsonPath("$[0].finalStatus").value("All 18 course files collected and verified"));

        // 14. Auto MoM & 5-column ATR reflect Department of CSE(AI&ML) and live DB records
        mockMvc.perform(get("/api/reports/mom/" + meetingId).session(principalSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departmentHeading").value("Department of CSE(AI&ML)"))
                .andExpect(jsonPath("$.items[0].agendaTitle").value("NBA Visit Preparation"));

        MvcResult atrRes = mockMvc.perform(get("/api/reports/atr/" + meetingId).session(secretarySession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departmentHeading").value("Department of CSE(AI&ML)"))
                .andExpect(jsonPath("$.reportHeading").value("ACTION TAKEN REPORT OF NBA ACCREDITATION REVIEW"))
                .andExpect(jsonPath("$.rows[0].finalStatus").value("All 18 course files collected and verified"))
                .andReturn();
        JsonNode atrJson = objectMapper.readTree(atrRes.getResponse().getContentAsString());
        assertThat(atrJson.get("rows").size()).isEqualTo(2);

        // 15. Dashboard counts reflect finalStatus entered count
        mockMvc.perform(get("/api/dashboard/summary").session(hodSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMeetings").value(1))
                .andExpect(jsonPath("$.totalAgendaItems").value(2))
                .andExpect(jsonPath("$.completedTasks").value(1));
    }
}
