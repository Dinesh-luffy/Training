-- LEFT JOIN: returns all students, displaying 'Not Assigned' when no department matches
USE join_demo;

SELECT s.student_id,
       s.student_name,
       COALESCE(d.department_name, 'Not Assigned') AS department_name
FROM Students s
LEFT JOIN Departments d
    ON s.department_id = d.department_id
ORDER BY s.student_id;
