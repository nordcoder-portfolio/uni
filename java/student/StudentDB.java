package info.kgeorgiy.ja.Korzhikov.student;

import info.kgeorgiy.java.advanced.student.GroupName;
import info.kgeorgiy.java.advanced.student.Student;
import info.kgeorgiy.java.advanced.student.StudentQuery;

import java.util.*;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class StudentDB implements StudentQuery {
    private final Comparator<Student> comparatorByName = Comparator.comparing(Student::firstName).
            thenComparing(Student::lastName).
            thenComparing(Student::id).
            thenComparing(Student::groupName);
    private final Comparator<Student> idComparator = Comparator.comparing(Student::id);

    @Override
    public List<String> getFirstNames(List<Student> students) {
        return mapToList(students, Student::firstName);
    }

    @Override
    public List<String> getLastNames(List<Student> students) {
        return mapToList(students, Student::lastName);
    }

    @Override
    public List<GroupName> getGroupNames(List<Student> students) {
        return mapToList(students, Student::groupName);
    }

    @Override
    public List<String> getFullNames(List<Student> students) {
        return mapToList(students, s -> s.firstName() + " " + s.lastName());
    }

    @Override
    public Set<String> getDistinctFirstNames(List<Student> students) {
        return new TreeSet<>(getFirstNames(students));
    }

    @Override
    public String getMaxStudentFirstName(List<Student> students) {
        return students.stream()
                .max(idComparator)
                .map(Student::firstName)
                .orElse("");
    }

    @Override
    public List<Student> sortStudentsById(Collection<Student> students) {
        return sortCollection(students, idComparator).collect(Collectors.toList());
    }

    @Override
    public List<Student> sortStudentsByName(Collection<Student> students) {
        return sortCollection(students, comparatorByName).collect(Collectors.toList());
    }

    @Override
    public List<Student> findStudentsByFirstName(Collection<Student> students, String name) {
        return findBySortedByNameAsList(students, s -> s.firstName().equals(name));
    }

    @Override
    public List<Student> findStudentsByLastName(Collection<Student> students, String name) {
        return findBySortedByNameAsList(students, s -> s.lastName().equals(name));
    }

    @Override
    public List<Student> findStudentsByGroup(Collection<Student> students, GroupName group) {
        return findBySortedByNameAsList(students, s -> s.groupName().equals(group));
    }

    @Override
    public Map<String, String> findStudentNamesByGroup(Collection<Student> students, GroupName group) {
        return students.stream()
                .filter(s -> s.groupName().equals(group))
                .collect(Collectors.toMap(Student::lastName, Student::firstName,
                        BinaryOperator.minBy(String::compareTo)));
    }

    // utils

    private <T> List<T> mapToList(List<Student> students, Function<Student, T> mapper) {
        return students.stream().map(mapper).collect(Collectors.toList());
    }

    private <T> Stream<T> sortCollection(Collection<T> collection, Comparator<T> comparator) {
        return collection
                .stream()
                .sorted(comparator);
    }


    private List<Student> findBySortedByNameAsList(Collection<Student> col, Predicate<Student> predicate) {
        return sortCollection(col, comparatorByName)
                .filter(predicate)
                .collect(Collectors.toList());
    }
}
