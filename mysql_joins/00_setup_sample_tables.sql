-- Setup script: creates sample tables and seed data for MySQL join examples
CREATE DATABASE IF NOT EXISTS join_demo;
USE join_demo;

DROP TABLE IF EXISTS Students;
DROP TABLE IF EXISTS Departments;
DROP TABLE IF EXISTS Employees;

CREATE TABLE Departments (
    department_id INT PRIMARY KEY,
    department_name VARCHAR(50) NOT NULL
);

CREATE TABLE Students (
    student_id INT PRIMARY KEY,
    student_name VARCHAR(50) NOT NULL,
    department_id INT NULL
);

INSERT INTO Departments (department_id, department_name) VALUES
(101, 'CSE'),
(102, 'ECE'),
(103, 'IT'),
(104, 'AI&DS');

INSERT INTO Students (student_id, student_name, department_id) VALUES
(1, 'Arun', 101),
(2, 'Bala', 102),
(3, 'Charan', 101),
(4, 'David', 103),
(5, 'Ethan', NULL);

CREATE TABLE Employees (
    employee_id INT PRIMARY KEY,
    employee_name VARCHAR(50) NOT NULL,
    manager_id INT NULL
);

INSERT INTO Employees (employee_id, employee_name, manager_id) VALUES
(1, 'Raj', NULL),
(2, 'Kumar', 1),
(3, 'Priya', 1),
(4, 'Ajay', 2),
(5, 'Divya', 2);
