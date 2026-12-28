package com.college.meetingtracker.repository;

import com.college.meetingtracker.model.AgendaItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AgendaItemRepository extends JpaRepository<AgendaItem, Long> {
    List<AgendaItem> findByMeeting_MeetingIdOrderByAgendaIdAsc(Long meetingId);
    long countByMeeting_MeetingId(Long meetingId);
}
