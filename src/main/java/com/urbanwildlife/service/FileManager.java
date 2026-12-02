package com.urbanwildlife.service;

import com.urbanwildlife.enums.AnimalCondition;
import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.IncidentStatus;
import com.urbanwildlife.enums.LocationRisk;
import com.urbanwildlife.enums.PriorityLevel;
import com.urbanwildlife.enums.TeamStatus;
import com.urbanwildlife.exceptions.FileOperationException;
import com.urbanwildlife.exceptions.InvalidInputException;
import com.urbanwildlife.model.Animal;
import com.urbanwildlife.model.Bird;
import com.urbanwildlife.model.Equipment;
import com.urbanwildlife.model.Location;
import com.urbanwildlife.model.Mammal;
import com.urbanwildlife.model.OtherAnimal;
import com.urbanwildlife.model.Reporter;
import com.urbanwildlife.model.Reptile;
import com.urbanwildlife.model.RescueIncident;
import com.urbanwildlife.model.RescueTeam;
import com.urbanwildlife.model.TeamMember;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class FileManager {

    // date and time format used in incidents.csv, e.g. 2026-11-28 09:15
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // used to check that the saved priority is correct
    private PriorityCalculator calculator = new PriorityCalculator();

    // reads teams.csv and makes a RescueTeam for each line
    public List<RescueTeam> loadTeams(String fileName) throws FileOperationException {
        List<RescueTeam> teams = new ArrayList<>();
        int dataLines = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line = reader.readLine(); // skip the header line
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                dataLines++;
                String[] parts = line.split(",");
                if (parts.length < 6) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": missing values");
                    continue;
                }

                try {
                    int maxIncidents = Integer.parseInt(parts[2].trim());
                    RescueTeam team = new RescueTeam(parts[0].trim(), parts[1].trim(), maxIncidents);
                    if (!team.hasValidDetails()) {
                        System.out.println("Skipping line " + lineNumber + " in " + fileName + ": invalid team details");
                        continue;
                    }
                    if (findTeam(team.getId(), teams) != null) {
                        System.out.println("Skipping line " + lineNumber + " in " + fileName + ": duplicate id " + team.getId());
                        continue;
                    }

                    // only UNAVAILABLE is loaded, ASSIGNED is worked out again from the incidents
                    TeamStatus status = TeamStatus.valueOf(parts[3].trim());
                    if (status == TeamStatus.UNAVAILABLE) {
                        team.setStatus(status);
                    }

                    String[] types = parts[4].split(";");
                    for (String type : types) {
                        team.addAnimalType(AnimalType.valueOf(type.trim()));
                    }

                    String[] items = parts[5].split(";");
                    for (String item : items) {
                        String[] itemParts = item.split(":");
                        team.addEquipment(new Equipment(itemParts[0].trim(), itemParts[1].trim()));
                    }

                    teams.add(team);
                } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": invalid data");
                }
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not read " + fileName);
        }
        System.out.println("Loaded " + teams.size() + " teams from " + fileName + ", skipped " + (dataLines - teams.size()));
        return teams;
    }

    // reads members.csv and adds each member to their team
    public void loadMembers(String fileName, List<RescueTeam> teams) throws FileOperationException {
        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line = reader.readLine(); // skip the header line
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 5) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": missing values");
                    continue;
                }

                RescueTeam team = findTeam(parts[1].trim(), teams);
                if (team == null) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": no team " + parts[1].trim());
                    continue;
                }

                TeamMember member = new TeamMember(parts[0].trim(), parts[2].trim(), parts[3].trim());
                String[] skills = parts[4].split(";");
                for (String skill : skills) {
                    member.addSkill(skill.trim());
                }
                team.addMember(member);
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not read " + fileName);
        }
    }

    // writes all teams back to teams.csv
    public void saveTeams(String fileName, List<RescueTeam> teams) throws FileOperationException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            writer.println("id,name,maxIncidents,status,animalTypes,equipment");

            for (RescueTeam team : teams) {
                String types = "";
                for (AnimalType type : team.getAnimalTypes()) {
                    if (!types.isEmpty()) {
                        types = types + ";";
                    }
                    types = types + type;
                }

                String items = "";
                for (Equipment item : team.getEquipment()) {
                    if (!items.isEmpty()) {
                        items = items + ";";
                    }
                    items = items + item.getId() + ":" + item.getName();
                }

                writer.println(team.getId() + "," + team.getName() + "," + team.getMaxIncidents()
                        + "," + team.getStatus() + "," + types + "," + items);
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not write " + fileName);
        }
    }

    // writes all members of all teams back to members.csv
    public void saveMembers(String fileName, List<RescueTeam> teams) throws FileOperationException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            writer.println("id,teamId,name,phone,skills");

            for (RescueTeam team : teams) {
                for (TeamMember member : team.getMembers()) {
                    String skills = "";
                    for (String skill : member.getSkills()) {
                        if (!skills.isEmpty()) {
                            skills = skills + ";";
                        }
                        skills = skills + skill;
                    }
                    writer.println(member.getId() + "," + team.getId() + "," + member.getName()
                            + "," + member.getPhone() + "," + skills);
                }
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not write " + fileName);
        }
    }

    // writes all incidents to incidents.csv
    public void saveIncidents(String fileName, List<RescueIncident> incidents) throws FileOperationException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            writer.println("id,animalType,species,condition,address,area,locationRisk,reporterId,"
                    + "reporterName,reporterPhone,numberOfAnimals,immediateDanger,specialRequirements,"
                    + "reportedTime,status,priorityScore,priorityLevel,teamId");

            for (RescueIncident incident : incidents) {
                Animal animal = incident.getAnimal();
                Location location = incident.getLocation();
                Reporter reporter = incident.getReporter();

                // priority is empty if it was never worked out
                String level = "";
                if (incident.getPriority() != null) {
                    level = incident.getPriority().toString();
                }

                // team id is empty if no team has been assigned yet
                String teamId = "";
                if (incident.getAssignedTeam() != null) {
                    teamId = incident.getAssignedTeam().getId();
                }

                writer.println(incident.getId() + "," + animal.getType() + "," + animal.getSpecies()
                        + "," + animal.getCondition() + "," + location.getAddress() + "," + location.getArea()
                        + "," + location.getRisk() + "," + reporter.getId() + "," + reporter.getName()
                        + "," + reporter.getPhone() + "," + incident.getNumberOfAnimals()
                        + "," + incident.isImmediateDanger() + "," + incident.getSpecialRequirements()
                        + "," + incident.getReportedTime().format(TIME_FORMAT) + "," + incident.getStatus()
                        + "," + incident.getPriorityScore() + "," + level + "," + teamId);
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not write " + fileName);
        }
    }

    // reads incidents.csv and links each incident back to its team
    public List<RescueIncident> loadIncidents(String fileName, List<RescueTeam> teams) throws FileOperationException {
        List<RescueIncident> incidents = new ArrayList<>();
        int dataLines = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line = reader.readLine(); // skip the header line
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                dataLines++;
                // -1 keeps empty values at the end, like an empty team id
                String[] parts = line.split(",", -1);
                if (parts.length < 18) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": missing values");
                    continue;
                }

                if (findIncident(parts[0].trim(), incidents) != null) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": duplicate id " + parts[0].trim());
                    continue;
                }

                try {
                    AnimalType type = AnimalType.valueOf(parts[1].trim());
                    AnimalCondition condition = AnimalCondition.valueOf(parts[3].trim());
                    Animal animal = createAnimal(type, parts[2].trim(), condition);

                    LocationRisk risk = LocationRisk.valueOf(parts[6].trim());
                    Location location = new Location(parts[4].trim(), parts[5].trim(), risk);
                    Reporter reporter = new Reporter(parts[7].trim(), parts[8].trim(), parts[9].trim());

                    int numberOfAnimals = Integer.parseInt(parts[10].trim());
                    boolean danger = Boolean.parseBoolean(parts[11].trim());

                    RescueIncident incident = new RescueIncident(parts[0].trim(), animal, location, reporter,
                            numberOfAnimals, danger, parts[12].trim());
                    incident.setReportedTime(LocalDateTime.parse(parts[13].trim(), TIME_FORMAT));

                    IncidentStatus status = IncidentStatus.valueOf(parts[14].trim());
                    incident.setStatus(status);

                    // the saved priority is put back instead of working it out again
                    // the score must be the same as the calculator gives and match the level
                    if (!parts[16].trim().isEmpty()) {
                        int score = Integer.parseInt(parts[15].trim());
                        PriorityLevel level = PriorityLevel.valueOf(parts[16].trim());
                        if (score != calculator.calculateScore(incident) || level != calculator.getLevel(score)) {
                            System.out.println("Skipping line " + lineNumber + " in " + fileName + ": invalid priority");
                            continue;
                        }
                        incident.setPriority(level, score);
                    }

                    String teamId = parts[17].trim();
                    if (!teamId.isEmpty()) {
                        RescueTeam team = findTeam(teamId, teams);
                        if (team == null) {
                            System.out.println("Skipping line " + lineNumber + " in " + fileName + ": no team " + teamId);
                            continue;
                        }
                        incident.setAssignedTeam(team);

                        // only unfinished incidents count towards the team's workload
                        if (status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS) {
                            team.addIncident();
                        }
                    } else if (status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS
                            || status == IncidentStatus.COMPLETED) {
                        System.out.println("Skipping line " + lineNumber + " in " + fileName + ": " + status + " but no team");
                        continue;
                    }

                    incidents.add(incident);
                } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException | DateTimeParseException e) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": invalid data");
                } catch (InvalidInputException e) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new FileOperationException("Could not read " + fileName);
        }
        System.out.println("Loaded " + incidents.size() + " incidents from " + fileName + ", skipped " + (dataLines - incidents.size()));
        return incidents;
    }

    // makes a report with the completed incidents first and then everything that is not finished,
    // shows it on the screen and saves it to a file
    public void generateReport(String fileName, List<RescueIncident> incidents) throws FileOperationException {
        int completed = 0;
        int pending = 0;

        String report = "URBAN WILDLIFE RESCUE - INCIDENT REPORT\n";
        report = report + "=======================================\n\n";

        report = report + "COMPLETED INCIDENTS\n";
        for (RescueIncident incident : incidents) {
            if (incident.getStatus() == IncidentStatus.COMPLETED) {
                report = report + getReportLine(incident) + "\n";
                completed++;
            }
        }
        if (completed == 0) {
            report = report + "None\n";
        }
        report = report + "Total completed: " + completed + "\n\n";

        // anything that is not completed still needs work, so it counts as pending
        report = report + "PENDING INCIDENTS\n";
        for (RescueIncident incident : incidents) {
            if (incident.getStatus() != IncidentStatus.COMPLETED) {
                report = report + getReportLine(incident) + "\n";
                pending++;
            }
        }
        if (pending == 0) {
            report = report + "None\n";
        }
        report = report + "Total pending: " + pending + "\n\n";
        report = report + "Total incidents: " + incidents.size() + "\n";

        // shown first so the user still sees it if the file cannot be written
        System.out.print(report);

        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            writer.print(report);
        } catch (IOException e) {
            throw new FileOperationException("Could not write " + fileName);
        }

        System.out.println("Report saved to " + fileName + " (" + completed + " completed, " + pending + " pending)");
    }

    // one line of the report for an incident
    private String getReportLine(RescueIncident incident) {
        String teamName = "No team yet";
        if (incident.getAssignedTeam() != null) {
            teamName = incident.getAssignedTeam().getName();
        }
        return incident.getId() + " | " + incident.getAnimal().getSpecies() + " x" + incident.getNumberOfAnimals()
                + " | " + incident.getLocation().getArea() + " | " + incident.getPriority()
                + " (" + incident.getPriorityScore() + ") | " + incident.getStatus() + " | " + teamName;
    }

    // makes the right kind of animal object from the type in the file
    private Animal createAnimal(AnimalType type, String species, AnimalCondition condition) {
        if (type == AnimalType.BIRD) {
            return new Bird(species, condition);
        } else if (type == AnimalType.MAMMAL) {
            return new Mammal(species, condition);
        } else if (type == AnimalType.REPTILE) {
            return new Reptile(species, condition);
        } else {
            return new OtherAnimal(species, condition);
        }
    }

    // finds an incident in the list by its id, or returns null
    private RescueIncident findIncident(String id, List<RescueIncident> incidents) {
        for (RescueIncident incident : incidents) {
            if (incident.getId().equalsIgnoreCase(id)) {
                return incident;
            }
        }
        return null;
    }

    // finds a team in the list by its id, or returns null
    private RescueTeam findTeam(String id, List<RescueTeam> teams) {
        for (RescueTeam team : teams) {
            if (team.getId().equalsIgnoreCase(id)) {
                return team;
            }
        }
        return null;
    }
}