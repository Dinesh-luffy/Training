-- SELF JOIN: lists each employee alongside their reporting manager
USE join_demo;

SELECT e.employee_name AS Employee,
       COALESCE(m.employee_name, 'No Manager (Lead)') AS Manager
FROM Employees e
LEFT JOIN Employees m
    ON e.manager_id = m.employee_id
ORDER BY e.employee_id;
