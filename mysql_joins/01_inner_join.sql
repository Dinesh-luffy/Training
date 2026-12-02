-- INNER JOIN: returns only rows where Students.department_id matches Departments.department_id
USE join_demo;

SELECT s.student_id, s.student_name, d.department_name
FROM Students s
INNER JOIN Departments d
    ON s.department_id = d.department_id
ORDER BY s.student_id;
