package com.scholarmate.admin;

import com.scholarmate.dto.AnalyticsResponse;
import com.scholarmate.dto.AnalyticsResponse.Count;
import com.scholarmate.dto.ApplicationResponse;
import com.scholarmate.dto.ScholarshipStatus;
import com.scholarmate.dto.ScholarshipSummary;
import com.scholarmate.dto.StudentProfileResponse;
import com.scholarmate.entity.ApplicationStatus;
import com.scholarmate.entity.Role;
import com.scholarmate.entity.Scholarship;
import com.scholarmate.entity.ScholarshipApplication;
import com.scholarmate.entity.StudentProfile;
import com.scholarmate.repository.ScholarshipApplicationRepository;
import com.scholarmate.repository.ScholarshipRepository;
import com.scholarmate.repository.StudentProfileRepository;
import com.scholarmate.service.ScholarshipService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Counts for the admin overview. Only totals: no names or contact details leave this class. */
@Service
public class AnalyticsService {

    /** States beyond this many are added up as "Other states". */
    static final int TOP_STATES = 8;

    private final StudentProfileRepository students;
    private final ScholarshipApplicationRepository applications;
    private final ScholarshipRepository scholarships;
    private final ScholarshipService scholarshipService;

    public AnalyticsService(StudentProfileRepository students, ScholarshipApplicationRepository applications,
                            ScholarshipRepository scholarships, ScholarshipService scholarshipService) {
        this.students = students;
        this.applications = applications;
        this.scholarships = scholarships;
        this.scholarshipService = scholarshipService;
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse overview() {
        LocalDate today = scholarshipService.today();
        List<StudentProfile> profiles = students.findAll().stream()
                .filter(p -> p.getUser().getRole() == Role.STUDENT).toList();
        List<ScholarshipApplication> apps = applications.findAll().stream()
                .filter(a -> a.getStudent().getUser().getRole() == Role.STUDENT).toList();
        List<Scholarship> all = scholarships.findAll();
        return new AnalyticsResponse(studentNumbers(profiles, today), applicationNumbers(apps),
                scholarshipNumbers(all, today));
    }

    private AnalyticsResponse.Students studentNumbers(List<StudentProfile> profiles, LocalDate today) {
        LocalDateTime monthAgo = today.minusDays(30).atStartOfDay();
        long joined = profiles.stream()
                .filter(p -> p.getUser().getCreatedAt() != null && !p.getUser().getCreatedAt().isBefore(monthAgo))
                .count();
        int total = StudentProfileResponse.TOTAL_FIELDS;
        List<Integer> filled = profiles.stream().map(StudentProfileResponse::completedFields).toList();
        long complete = filled.stream().filter(n -> n == total).count();
        int average = filled.isEmpty() ? 0
                : (int) Math.round(filled.stream().mapToInt(Integer::intValue).average().orElse(0) * 100.0 / total);
        List<Count> completion = List.of(
                new Count("Not started", filled.stream().filter(n -> n == 0).count()),
                new Count("Under half", filled.stream().filter(n -> n > 0 && n * 2 < total).count()),
                new Count("Half or more", filled.stream().filter(n -> n * 2 >= total && n < total).count()),
                new Count("Complete", complete));
        return new AnalyticsResponse.Students(profiles.size(), joined, complete, average, completion,
                group(profiles, p -> p.getCategory() == null ? null : p.getCategory().name()),
                topStates(group(profiles, StudentProfile::getDomicileState)),
                group(profiles, p -> p.getEducationLevel() == null ? null : p.getEducationLevel().name()));
    }

    private AnalyticsResponse.Applications applicationNumbers(List<ScholarshipApplication> apps) {
        Map<ApplicationStatus, Long> byStatus = apps.stream()
                .collect(Collectors.groupingBy(ScholarshipApplication::getStatus, Collectors.counting()));
        List<Count> statusCounts = Arrays.stream(ApplicationStatus.values())
                .map(s -> new Count(ApplicationResponse.statusLabel(s), byStatus.getOrDefault(s, 0L)))
                .toList();
        long awarded = byStatus.getOrDefault(ApplicationStatus.AWARDED, 0L);
        long decided = awarded + byStatus.getOrDefault(ApplicationStatus.NOT_SELECTED, 0L);
        Integer rate = decided == 0 ? null : (int) Math.round(awarded * 100.0 / decided);
        long amount = apps.stream().filter(a -> a.getStatus() == ApplicationStatus.AWARDED)
                .map(a -> a.getScholarship().getAmountValue()).filter(v -> v != null)
                .mapToLong(Long::longValue).sum();
        List<Count> mostTracked = apps.stream()
                .collect(Collectors.groupingBy(a -> a.getScholarship().getTitle(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(5).map(e -> new Count(e.getKey(), e.getValue())).toList();
        return new AnalyticsResponse.Applications(apps.size(), statusCounts, rate, amount, mostTracked);
    }

    private static AnalyticsResponse.Scholarships scholarshipNumbers(List<Scholarship> all, LocalDate today) {
        List<Scholarship> active = all.stream().filter(Scholarship::isActive).toList();
        long open = active.stream().filter(s -> ScholarshipSummary.statusOn(s, today) == ScholarshipStatus.OPEN).count();
        long closingSoon = active.stream()
                .filter(s -> ScholarshipSummary.statusOn(s, today) == ScholarshipStatus.OPEN
                        && !s.getDeadline().isAfter(today.plusDays(30)))
                .count();
        return new AnalyticsResponse.Scholarships(active.size(), all.size() - active.size(), open, closingSoon);
    }

    /** Counts by a value, largest first; students who haven't said are counted as "Not given", last. */
    static <T> List<Count> group(List<T> items, Function<T, String> key) {
        Map<String, Long> counts = items.stream().collect(Collectors.groupingBy(
                i -> key.apply(i) == null ? "" : key.apply(i), LinkedHashMap::new, Collectors.counting()));
        Long notGiven = counts.remove("");
        List<Count> result = new java.util.ArrayList<>(counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(e -> new Count(e.getKey(), e.getValue())).toList());
        if (notGiven != null) {
            result.add(new Count("Not given", notGiven));
        }
        return result;
    }

    static List<Count> topStates(List<Count> byState) {
        List<Count> named = byState.stream().filter(c -> !c.label().equals("Not given")).toList();
        if (named.size() <= TOP_STATES) {
            return byState;
        }
        List<Count> result = new java.util.ArrayList<>(named.subList(0, TOP_STATES));
        result.add(new Count("Other states", named.subList(TOP_STATES, named.size()).stream()
                .mapToLong(Count::count).sum()));
        byState.stream().filter(c -> c.label().equals("Not given")).forEach(result::add);
        return result;
    }

}
