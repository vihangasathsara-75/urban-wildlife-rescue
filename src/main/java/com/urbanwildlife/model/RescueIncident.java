package com.urbanwildlife.model;

import com.urbanwildlife.enums.IncidentStatus;
import com.urbanwildlife.enums.PriorityLevel;
import com.urbanwildlife.exceptions.InvalidInputException;
import java.time.LocalDateTime;

public class RescueIncident {

    private String id;
    private Animal animal;
    private Location location;
    private Reporter reporter;
    private int numberOfAnimals;
    private boolean immediateDanger;
    private String specialRequirements;
    private LocalDateTime reportedTime;
    private IncidentStatus status;
    private PriorityLevel priority;
    private int priorityScore;
    private RescueTeam assignedTeam;

    public RescueIncident(String id, Animal animal, Location location, Reporter reporter,
                          int numberOfAnimals, boolean immediateDanger,
                          String specialRequirements) throws InvalidInputException {

        // checking the details before the incident is made
        if (animal == null || isEmpty(animal.getSpecies())) {
            throw new InvalidInputException("Animal species is missing");
        }
        if (location == null || isEmpty(location.getAddress()) || isEmpty(location.getArea())) {
            throw new InvalidInputException("Location is missing");
        }
        if (reporter == null || isEmpty(reporter.getName())) {
            throw new InvalidInputException("Reporter name is missing");
        }
        if (reporter.getPhone() == null || !reporter.getPhone().matches("[0-9]{10}")) {
            throw new InvalidInputException("Phone number must be 10 digits");
        }

        if (numberOfAnimals < 1) {
            throw new InvalidInputException("Number of animals must be at least 1");
        }
        this.id = id;
        this.animal = animal;
        this.location = location;
        this.reporter = reporter;
        this.numberOfAnimals = numberOfAnimals;
        this.immediateDanger = immediateDanger;
        this.specialRequirements = specialRequirements;
        this.reportedTime = LocalDateTime.now();
        this.status = IncidentStatus.REPORTED;
    }

    public String getId() {
        return id;
    }

    public Animal getAnimal() {
        return animal;
    }

    public Location getLocation() {
        return location;
    }

    public Reporter getReporter() {
        return reporter;
    }

    public int getNumberOfAnimals() {
        return numberOfAnimals;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public String getSpecialRequirements() {
        return specialRequirements;
    }

    public LocalDateTime getReportedTime() {
        return reportedTime;
    }

    // used as an incident need to keep its old time
    public void setReportedTime(LocalDateTime reportedTime) {
        this.reportedTime = reportedTime;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public PriorityLevel getPriority() {
        return priority;
    }

    public int getPriorityScore() {
        return priorityScore;
    }

    public void setPriority(PriorityLevel priority, int score) {
        this.priority = priority;
        this.priorityScore = score;

    }

    public RescueTeam getAssignedTeam() {
        return assignedTeam;
    }

    public void setAssignedTeam(RescueTeam assignedTeam) {
        this.assignedTeam = assignedTeam;
    }

    // true if the text is null or only spaces
    private boolean isEmpty(String text) {
        return text == null || text.trim().isEmpty();
    }

    @Override
    public String toString() {
        return id + " | " + animal.getSpecies() + " x" + numberOfAnimals
                + " | " + location.getArea() + " | " + status
                + " | Priority: " + (priority == null ? "Not set" : priority);
    }
}