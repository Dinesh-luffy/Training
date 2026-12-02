-- CROSS JOIN: Cartesian product combining every student with every department
USE join_demo;

SELECT s.student_name, d.department_name
FROM Students s
CROSS JOIN Departments d
ORDER BY s.student_id, d.department_id;
