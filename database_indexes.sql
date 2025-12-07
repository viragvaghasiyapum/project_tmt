-- Database Indexes for Optimized Search Performance
-- Execute these in H2 database for better search performance
-- NOTE: H2 does not support function-based indexes like PostgreSQL
-- Use column indexes directly instead of LOWER(column)

-- THESIS TABLE INDEXES

-- Primary search fields (most frequently searched)
CREATE INDEX IF NOT EXISTS idx_thesis_title ON thesis(title);
CREATE INDEX IF NOT EXISTS idx_thesis_examiner ON thesis(examiner);
CREATE INDEX IF NOT EXISTS idx_thesis_reviewer ON thesis(reviewer);
CREATE INDEX IF NOT EXISTS idx_thesis_comment ON thesis(comment);

-- Date range searches
CREATE INDEX IF NOT EXISTS idx_thesis_start_date ON thesis(start_date);
CREATE INDEX IF NOT EXISTS idx_thesis_end_date ON thesis(end_date);
CREATE INDEX IF NOT EXISTS idx_thesis_submitted_date ON thesis(submitted_date);

-- Boolean filters (for requirement_met, alumni_participation)
CREATE INDEX IF NOT EXISTS idx_thesis_requirement_met ON thesis(requirement_met);
CREATE INDEX IF NOT EXISTS idx_thesis_alumni_part ON thesis(alumni_participation);

-- Foreign key index (should exist, but ensuring)
CREATE INDEX IF NOT EXISTS idx_thesis_student_id ON thesis(student_id);

-- Composite index for common filter combinations
CREATE INDEX IF NOT EXISTS idx_thesis_examiner_dates 
    ON thesis(examiner, start_date, requirement_met);

-- Covering index for list queries (includes most displayed columns)
CREATE INDEX IF NOT EXISTS idx_thesis_list_covering 
    ON thesis(start_date DESC, id, student_id, examiner, reviewer, requirement_met);

-- STUDENT TABLE INDEXES

-- Primary search fields
CREATE INDEX IF NOT EXISTS idx_student_name ON students(name);
CREATE INDEX IF NOT EXISTS idx_student_surname ON students(surname);
CREATE INDEX IF NOT EXISTS idx_student_student_id ON students(student_id);
CREATE INDEX IF NOT EXISTS idx_student_uni_email ON students(uni_email);

-- Filter fields
CREATE INDEX IF NOT EXISTS idx_student_degree ON students(degree);
CREATE INDEX IF NOT EXISTS idx_student_field_of_study ON students(field_of_study);

-- Composite index for student listing
CREATE INDEX IF NOT EXISTS idx_student_list_covering 
    ON students(surname, name, student_id, uni_email, degree);

-- PERFORMANCE NOTES:
-- 1. H2 doesn't support function-based indexes (LOWER, CONCAT, etc.)
-- 2. Indexes on base columns still improve LIKE query performance
-- 3. Case-insensitive search will be slightly slower than with LOWER() indexes
-- 4. For PostgreSQL migration, use function-based indexes for better performance
-- 5. Composite indexes should match query WHERE clause order
-- 6. Date indexes support range queries efficiently

-- VERIFY INDEXES (run after creation):
-- SELECT * FROM INFORMATION_SCHEMA.INDEXES WHERE TABLE_NAME IN ('THESIS', 'STUDENTS');

-- ANALYZE QUERY PERFORMANCE (example):
-- EXPLAIN SELECT * FROM thesis WHERE LOWER(title) LIKE '%search%';
