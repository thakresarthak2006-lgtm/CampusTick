
package com.sarthak.aiattendance.service;

import com.sarthak.aiattendance.entity.Subject;
import com.sarthak.aiattendance.entity.Teacher;
import com.sarthak.aiattendance.repository.SubjectRepository;
import com.sarthak.aiattendance.repository.TeacherRepository;

import org.springframework.stereotype.Service;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;

    public SubjectService(SubjectRepository subjectRepository,
                          TeacherRepository teacherRepository) {
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
    }

    public Subject createSubject(String subjectName,
                                 String courseCode,
                                 Long teacherId) {

        if (subjectRepository.findByCourseCode(courseCode).isPresent()) {
            throw new IllegalArgumentException("Course code already exists");
        }

        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found"));

        Subject subject = new Subject();
        subject.setSubjectName(subjectName);
        subject.setCourseCode(courseCode);
        subject.setTeacher(teacher);

        return subjectRepository.save(subject);
    }
}
