package com.scholarmate.service;

import com.scholarmate.dto.StudentProfileRequest;
import com.scholarmate.dto.StudentProfileResponse;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.exception.ResourceNotFoundException;
import com.scholarmate.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Every method takes the email from the login token, never an id from the request, so a
 * student can only ever reach their own profile.
 */
@Service
public class StudentProfileService {

    private final StudentProfileRepository repository;

    public StudentProfileService(StudentProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getForEmail(String email) {
        return StudentProfileResponse.from(findByEmail(email));
    }

    @Transactional
    public StudentProfileResponse updateForEmail(StudentProfileRequest request, String email) {
        StudentProfile profile = findByEmail(email);
        profile.getUser().setFullName(request.fullName().trim());
        profile.setGender(request.gender());
        profile.setCategory(request.category());
        profile.setDomicileState(blankToNull(request.domicileState()));
        profile.setHasDisability(request.hasDisability());
        profile.setMinority(request.minority());
        profile.setEducationLevel(request.educationLevel());
        profile.setCourse(blankToNull(request.course()));
        profile.setInstitution(blankToNull(request.institution()));
        profile.setYearOfStudy(request.yearOfStudy());
        profile.setCgpa(request.cgpa());
        profile.setClass10Percentage(request.class10Percentage());
        profile.setClass12Percentage(request.class12Percentage());
        profile.setBpl(request.bpl());
        profile.setAnnualFamilyIncome(request.annualFamilyIncome());
        return StudentProfileResponse.from(repository.saveAndFlush(profile));
    }

    public StudentProfile findByEmail(String email) {
        return repository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
