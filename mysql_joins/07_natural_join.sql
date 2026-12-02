-- NATURAL JOIN: automatically joins Students and Departments on their shared department_id column
USE join_demo;

SELECT student_id, student_name, department_id, department_name
FROM Students
NATURAL JOIN Departments
ORDER BY student_id;
