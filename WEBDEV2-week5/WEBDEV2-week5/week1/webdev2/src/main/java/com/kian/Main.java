package com.kian;

import java.util.List;
import java.util.stream.Collectors;

public class Main {

    public static void main(String[] args) {

        Roster roster = new Roster();

        roster.addStudent(new Student("kian", 19, "BSIT"));
        roster.addStudent(new Student("Mark", 20, "BSIT"));
        roster.addStudent(new Student("Joshua", 17, "BSCS"));
        roster.addStudent(new Student("Daniel", 21, "BSIT"));
        roster.addStudent(new Student("Kevin", 18, "BSIT"));
        roster.addStudent(new Student("Miguel", 16, "BSCS"));

        System.out.println("===== STUDENT ROSTER =====");

        for (Student student : roster.getStudents()) {
            System.out.println(student);
        }

        System.out.println();

        System.out.println("===== EXCEPTION HANDLING =====");

        try {
            Student invalidStudent = new Student("Invalid Student", -5, "BSIT");
            roster.addStudent(invalidStudent);
        } catch (InvalidAgeException e) {
            System.out.println("Exception caught: " + e.getMessage());
        }

        System.out.println("Program continues running after handling the exception.");

        System.out.println();

        System.out.println("===== STREAM-BASED ROSTER REPORT =====");

        List<String> adultStudents = roster.getStudents()
                .stream()
                .filter(student -> student.getAge() >= 18)
                .map(Student::getName)
                .collect(Collectors.toList());

        System.out.println("Students aged 18 or older:");

        for (String name : adultStudents) {
            System.out.println("- " + name);
        }

        System.out.println("Qualified student count: " + adultStudents.size());
    }
}