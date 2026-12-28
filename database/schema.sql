-- College Meeting Tracker v4 - MySQL Schema Reference
-- Institution: GSSS Institute of Engineering and Technology for Women, Mysuru
-- Department: CSE(AI&ML)
-- Note: Hibernate ddl-auto=update will automatically create/update these tables on startup.

CREATE DATABASE IF NOT EXISTS college_meeting_tracker_v4
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE college_meeting_tracker_v4;

CREATE TABLE IF NOT EXISTS users (
    user_id     BIGINT NOT NULL AUTO_INCREMENT,
    name        VARCHAR(120) NOT NULL,
    email       VARCHAR(160) NOT NULL,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20) NOT NULL,
    department  VARCHAR(80) NOT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_users_email (email),
    CONSTRAINT chk_users_role CHECK (role IN ('HOD', 'FACULTY', 'PRINCIPAL', 'SECRETARY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS meetings (
    meeting_id    BIGINT NOT NULL AUTO_INCREMENT,
    meeting_title VARCHAR(255) NOT NULL,
    meeting_type  VARCHAR(80) NOT NULL,
    department    VARCHAR(50) NOT NULL,
    meeting_date  DATE NOT NULL,
    meeting_time   TIME NOT NULL,
    venue          VARCHAR(200) NOT NULL,
    default_agenda TEXT NULL,
    created_by     BIGINT NOT NULL,
    PRIMARY KEY (meeting_id),
    KEY idx_meetings_date (meeting_date),
    KEY idx_meetings_dept (department),
    KEY idx_meetings_type (meeting_type),
    CONSTRAINT fk_meetings_created_by FOREIGN KEY (created_by) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS agenda_items (
    agenda_id      BIGINT NOT NULL AUTO_INCREMENT,
    meeting_id     BIGINT NOT NULL,
    agenda_title   VARCHAR(255) NOT NULL,
    discussion     TEXT NULL,
    action_planned TEXT NULL,
    in_charge_id   BIGINT NULL,
    PRIMARY KEY (agenda_id),
    KEY idx_agenda_meeting (meeting_id),
    KEY idx_agenda_in_charge (in_charge_id),
    CONSTRAINT fk_agenda_meeting FOREIGN KEY (meeting_id) REFERENCES meetings (meeting_id) ON DELETE CASCADE,
    CONSTRAINT fk_agenda_in_charge FOREIGN KEY (in_charge_id) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS action_items (
    action_id        BIGINT NOT NULL AUTO_INCREMENT,
    agenda_id        BIGINT NOT NULL,
    meeting_id       BIGINT NOT NULL,
    task_description TEXT NOT NULL,
    action_planned   TEXT NOT NULL,
    assigned_to      BIGINT NOT NULL,
    status           VARCHAR(40) NOT NULL DEFAULT '',
    final_status     TEXT NOT NULL,
    created_at       DATETIME(6) NOT NULL,
    updated_at       DATETIME(6) NOT NULL,
    PRIMARY KEY (action_id),
    UNIQUE KEY uk_action_agenda (agenda_id),
    KEY idx_action_meeting (meeting_id),
    KEY idx_action_assigned_to (assigned_to),
    CONSTRAINT fk_action_agenda FOREIGN KEY (agenda_id) REFERENCES agenda_items (agenda_id) ON DELETE CASCADE,
    CONSTRAINT fk_action_meeting FOREIGN KEY (meeting_id) REFERENCES meetings (meeting_id) ON DELETE CASCADE,
    CONSTRAINT fk_action_assigned_to FOREIGN KEY (assigned_to) REFERENCES users (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
