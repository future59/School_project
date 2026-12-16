-- =====================================================================
-- Seed data. Run AFTER schema.sql.
-- Test accounts (password for ALL of them): 123456
--   admin    -> ADMIN
--   advisor1, advisor2 -> ADVISOR (assigned to CS classes / SE classes)
--   rep1, rep2         -> CLASS_REP (CS Class 1 / SE Class 1)
--   stu1..stu4         -> STUDENT
-- =====================================================================

USE evaluation_db;

-- ---- evaluation terms: 2026-2027 semester 1 is the ACTIVE term ----
INSERT INTO evaluation_term (id, academic_year, semester, is_active) VALUES
    (1, '2025-2026', 2, 0),
    (2, '2026-2027', 1, 1);

-- ---- majors ----
INSERT INTO major (id, name, code) VALUES
    (1, 'Computer Science', 'CS'),
    (2, 'Software Engineering', 'SE');

-- ---- users (class_id is set later, after classes exist) ----
INSERT INTO user (id, username, password_hash, real_name, role, student_no, class_id) VALUES
    (1, 'admin',    '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'System Admin', 'ADMIN',    NULL,       NULL),
    (2, 'advisor1', '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Zhang Wei',    'ADVISOR',  NULL,       NULL),
    (3, 'advisor2', '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Li Na',        'ADVISOR',  NULL,       NULL),
    (4, 'rep1',     '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Wang Fang',    'CLASS_REP','20230101', NULL),
    (5, 'rep2',     '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Chen Jie',     'CLASS_REP','20230105', NULL),
    (6, 'stu1',     '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Li Hua',       'STUDENT',  '20230102', NULL),
    (7, 'stu2',     '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Zhao Lei',     'STUDENT',  '20230103', NULL),
    (8, 'stu3',     '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Sun Li',       'STUDENT',  '20230106', NULL),
    (9, 'stu4',     '$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.', 'Zhou Yang',    'STUDENT',  '20230104', NULL);

-- ---- classes ----
INSERT INTO class (id, name, major_id, advisor_id, class_rep_id) VALUES
    (1, 'CS Class 1', 1, 2, 4),
    (2, 'CS Class 2', 1, 2, NULL),
    (3, 'SE Class 1', 2, 3, 5),
    (4, 'SE Class 2', 2, 3, NULL);

-- ---- now that classes exist, put students into their classes ----
UPDATE user SET class_id = 1 WHERE id = 4;  -- rep1  -> CS Class 1
UPDATE user SET class_id = 3 WHERE id = 5;  -- rep2  -> SE Class 1
UPDATE user SET class_id = 1 WHERE id = 6;  -- stu1  -> CS Class 1
UPDATE user SET class_id = 1 WHERE id = 7;  -- stu2  -> CS Class 1
UPDATE user SET class_id = 3 WHERE id = 8;  -- stu3  -> SE Class 1
UPDATE user SET class_id = 2 WHERE id = 9;  -- stu4  -> CS Class 2

-- ---- categories for the ACTIVE term (2: 2026-2027, semester 1) ----
INSERT INTO category (id, term_id, name, description, points_cap, weight, sort_order) VALUES
    (1, 2, 'Civic & Ethical Conduct',      'Moral performance, discipline awards',                    5.00,  0.5000, 1),
    (2, 2, 'Cultural & Sports Activities', 'School cultural or sports events',                       10.00, 0.5000, 2),
    (3, 2, 'Volunteer Service',            'Community service, volunteer work',                      10.00, 0.5000, 3),
    (4, 2, 'Competition Awards',           'Academic or technical competitions',                     15.00, 1.0000, 4);

-- ---- categories for the INACTIVE term (1) so term isolation is testable ----
INSERT INTO category (id, term_id, name, description, points_cap, weight, sort_order) VALUES
    (5, 1, 'Volunteer Service', 'Previous term volunteer category', 10.00, 0.5000, 1),
    (6, 1, 'Competition Awards', 'Previous term award category',    15.00, 1.0000, 2);
