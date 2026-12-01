package com.urbanwildlife.service;

import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.TeamStatus;
import com.urbanwildlife.exceptions.FileOperationException;
import com.urbanwildlife.model.Equipment;
import com.urbanwildlife.model.RescueTeam;
import com.urbanwildlife.model.TeamMember;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class FileManager {

    // reads teams.csv and makes a RescueTeam for each line
    public List<RescueTeam> loadTeams(String fileName) throws FileOperationException {
        List<RescueTeam> teams = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(fileName))) {
            String line = reader.readLine(); // skip the header line
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 6) {
                    System.out.println("Skipping line " + lineNumber + " in " + fileName + ": missing values");
                    continue;
                }

                try {
                    int maxIncidents = Integer.parseInt(parts[2].trim());
                    RescueTeam team = new RescueTeam(parts[0].trim(), parts[1].trim(), maxIncidents);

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