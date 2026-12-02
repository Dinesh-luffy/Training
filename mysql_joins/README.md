# MySQL Joins Practice Scripts

A collection of standalone MySQL scripts demonstrating all common SQL join types using sample `Students`, `Departments`, and `Employees` tables.

## Files
1. `00_setup_sample_tables.sql` — Creates the `join_demo` database, tables, and sample records.
2. `01_inner_join.sql` — Returns students who belong to a matching department.
3. `02_left_join.sql` — Returns all students, including those without an assigned department.
4. `03_right_join.sql` — Returns all departments, including those with no enrolled students.
5. `04_full_outer_join_mysql_workaround.sql` — Emulates `FULL OUTER JOIN` in MySQL using `LEFT JOIN ... UNION ... RIGHT JOIN`.
6. `05_cross_join.sql` — Produces the Cartesian product of students and departments.
7. `06_self_join.sql` — Maps each employee to their reporting manager within the same table.
8. `07_natural_join.sql` — Joins `Students` and `Departments` automatically on the shared `department_id` column.

## How to Run
Execute `00_setup_sample_tables.sql` first in MySQL Workbench or the `mysql` CLI, then run any of the join scripts `01` through `07`.
