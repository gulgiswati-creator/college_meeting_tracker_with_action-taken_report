package com.college.meetingtracker.repository;

import com.college.meetingtracker.model.ActionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ActionItemRepository extends JpaRepository<ActionItem, Long> {
    Optional<ActionItem> findByAgendaItem_AgendaId(Long agendaId);
    boolean existsByAgendaItem_AgendaId(Long agendaId);
    List<ActionItem> findByMeeting_MeetingIdOrderByAgendaItem_AgendaIdAsc(Long meetingId);
    List<ActionItem> findByAssignedTo_UserIdOrderByUpdatedAtDescActionIdDesc(Long userId);
    List<ActionItem> findAllByOrderByUpdatedAtDescActionIdDesc();
    long countByMeeting_MeetingId(Long meetingId);
    long countByAssignedTo_UserId(Long userId);

    @Query("SELECT COUNT(a) FROM ActionItem a WHERE TRIM(a.finalStatus) <> ''")
    long countWithFinalStatus();

    @Query("SELECT COUNT(a) FROM ActionItem a WHERE a.assignedTo.userId = :userId AND TRIM(a.finalStatus) <> ''")
    long countByAssignedToWithFinalStatus(@Param("userId") Long userId);
}
