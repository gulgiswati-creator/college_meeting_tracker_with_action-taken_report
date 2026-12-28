package com.college.meetingtracker.model;

import jakarta.persistence.*;

@Entity
@Table(name = "agenda_items")
public class AgendaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "agenda_id")
    private Long agendaId;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "meeting_id", nullable = false, foreignKey = @ForeignKey(name = "fk_agenda_meeting"))
    private Meeting meeting;

    @Column(name = "agenda_title", nullable = false, length = 255)
    private String agendaTitle;

    @Column(name = "discussion", columnDefinition = "TEXT")
    private String discussion = "";

    @Column(name = "action_planned", columnDefinition = "TEXT")
    private String actionPlanned = "";

    @ManyToOne(fetch = FetchType.EAGER, optional = true)
    @JoinColumn(name = "in_charge_id", foreignKey = @ForeignKey(name = "fk_agenda_in_charge"))
    private User inCharge;

    @OneToOne(mappedBy = "agendaItem", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private ActionItem actionItem;

    public AgendaItem() {
    }

    public Long getAgendaId() {
        return agendaId;
    }

    public void setAgendaId(Long agendaId) {
        this.agendaId = agendaId;
    }

    public Meeting getMeeting() {
        return meeting;
    }

    public void setMeeting(Meeting meeting) {
        this.meeting = meeting;
    }

    public String getAgendaTitle() {
        return agendaTitle;
    }

    public void setAgendaTitle(String agendaTitle) {
        this.agendaTitle = agendaTitle;
    }

    public String getDiscussion() {
        return discussion;
    }

    public void setDiscussion(String discussion) {
        this.discussion = discussion;
    }

    public String getActionPlanned() {
        return actionPlanned;
    }

    public void setActionPlanned(String actionPlanned) {
        this.actionPlanned = actionPlanned;
    }

    public User getInCharge() {
        return inCharge;
    }

    public void setInCharge(User inCharge) {
        this.inCharge = inCharge;
    }

    public ActionItem getActionItem() {
        return actionItem;
    }

    public void setActionItem(ActionItem actionItem) {
        this.actionItem = actionItem;
    }
}
