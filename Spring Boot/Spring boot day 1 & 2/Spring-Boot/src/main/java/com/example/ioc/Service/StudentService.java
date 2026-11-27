package com.example.ioc.Service;

import com.example.ioc.Model.Student;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class StudentService {
    private final List<Student> students = new ArrayList<>(
            Arrays.asList(new Student(1, "ram", "spring"), new Student(2, "ravi", "javascript")));

    public List<Student> getAllStudents() {
        return students;
    }

    public Student getStudentByRollNo(int rollno) {
        return students.get(findIndexByRollNo(rollno));
    }

    public void addStudent(Student std) {
        students.add(std);
    }

    public String updateStudent(Student std) {
        students.set(findIndexByRollNo(std.getRno()), std);
        return "updated";
    }

    public String deleteStudentByRollNo(int rollno) {
        students.remove(findIndexByRollNo(rollno));
        return "deleted";
    }

    private int findIndexByRollNo(int rollno) {
        int index = 0;
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i).getRno() == rollno) {
                index = i;
            }
        }
        return index;
    }
}
