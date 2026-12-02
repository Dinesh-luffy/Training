-- RIGHT JOIN: returns all departments, including departments with zero students
USE join_demo;

SELECT s.student_id,
       s.student_name,
       d.department_name
FROM Students s
RIGHT JOIN Departments d
    ON s.department_id = d.department_id
ORDER BY d.department_id, s.student_id;
