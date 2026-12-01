package com.urbanwildlife;

import com.urbanwildlife.enums.AnimalCondition;
import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.IncidentStatus;
import com.urbanwildlife.enums.LocationRisk;
import com.urbanwildlife.exceptions.IncidentNotFoundException;
import com.urbanwildlife.exceptions.InvalidInputException;
import com.urbanwildlife.exceptions.NoAvailableTeamException;
import com.urbanwildlife.model.*;
import com.urbanwildlife.service.IncidentManager;
import java.util.List;
import com.urbanwildlife.exceptions.FileOperationException;
import com.urbanwildlife.service.FileManager;

public class Main {

    public static void main(String[] args) {

        IncidentManager manager = new IncidentManager();

        // making a team
        TeamMember nimal = new TeamMember("M001", "Nimal", "0771234567");
        nimal.addSkill("Bird Handling");
        nimal.addSkill("Tree Rescue");

        TeamMember kasun = new TeamMember("M002", "Kasun", "0779876543");
        kasun.addSkill("Mammal Handling");

        RescueTeam team = new RescueTeam("T001", "Alpha Team", 2);
        team.addAnimalType(AnimalType.BIRD);
        team.addAnimalType(AnimalType.MAMMAL);
        team.addMember(nimal);
        team.addMember(kasun);
        team.addEquipment(new Equipment("E001", "Ladder"));
        team.addEquipment(new Equipment("E002", "Bird Net"));
        manager.addTeam(team);
        System.out.println(team);

        Location location = new Location("12 Galle Road", "Colombo 03", LocationRisk.MEDIUM);
        Reporter reporter = new Reporter("R001", "Saman", "0712223334");

        try {
            // reporting an incident - the manager gives it an id and a priority
            Animal owl = new Bird("Owl", AnimalCondition.TRAPPED);
            RescueIncident incident = manager.reportIncident(owl, location, reporter,
                    1, true, "Stuck in a tall tree");
            System.out.println(incident);

            // finding and assigning a team
            List<RescueTeam> suitableTeams = manager.findTeamsForIncident(incident.getId());
            System.out.println("Suitable teams: " + suitableTeams);
            manager.assignTeam(incident.getId(), suitableTeams.get(0));
            System.out.println(incident);
            System.out.println(team);

            // a second bird - Alpha Team can take 2 incidents so it is still free
            Animal crow = new Bird("Crow", AnimalCondition.INJURED);
            RescueIncident second = manager.reportIncident(crow, location, reporter,
                    1, false, "Hurt wing");
            manager.assignTeam(second.getId(), team);
            System.out.println(second);
            System.out.println(team);

            // the team starts and finishes the rescue
            manager.updateStatus(incident.getId(), IncidentStatus.IN_PROGRESS);
            System.out.println(incident);
            manager.updateStatus(incident.getId(), IncidentStatus.COMPLETED);
            System.out.println(incident);
            System.out.println(team);
        } catch (InvalidInputException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (IncidentNotFoundException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (NoAvailableTeamException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // a snake - no team handles reptiles
        try {
            Animal snake = new Reptile("Cobra", AnimalCondition.DISPLACED);
            RescueIncident snakeIncident = manager.reportIncident(snake, location, reporter,
                    1, false, "In a garden");
            manager.findTeamsForIncident(snakeIncident.getId());
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }



        // completing an incident that has not started
        try {
            manager.updateStatus("INC003", IncidentStatus.COMPLETED);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }

        // searching for an incident that does not exist
        try {
            manager.findIncident("INC099");
        } catch (IncidentNotFoundException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // testing 0 animals
        try {
            manager.reportIncident(new Bird("Crow", AnimalCondition.INJURED), location, reporter,
                    0, false, "");
        } catch (InvalidInputException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // testing loading and saving teams with csv files
        System.out.println();
        System.out.println("--- Loading teams from file ---");
        FileManager fileManager = new FileManager();
        try {
            List<RescueTeam> loadedTeams = fileManager.loadTeams("data/teams.csv");
            fileManager.loadMembers("data/members.csv", loadedTeams);
            for (RescueTeam t : loadedTeams) {
                System.out.println(t + " | handles " + t.getAnimalTypes());
            }
            fileManager.saveTeams("data/teams.csv", loadedTeams);
            fileManager.saveMembers("data/members.csv", loadedTeams);
            System.out.println("Teams saved");

            fileManager.loadTeams("data/missing.csv");
        } catch (FileOperationException e) {
            System.out.println("Error: " + e.getMessage());
        }
        // testing loading and saving incidents and making the report
        System.out.println();
        System.out.println("--- Loading incidents from file ---");
        try {
            List<RescueTeam> fileTeams = fileManager.loadTeams("data/teams.csv");
            fileManager.loadMembers("data/members.csv", fileTeams);
            List<RescueIncident> fileIncidents = fileManager.loadIncidents("data/incidents.csv", fileTeams);

            for (RescueIncident i : fileIncidents) {
                String teamName = "No team yet";
                if (i.getAssignedTeam() != null) {
                    teamName = i.getAssignedTeam().getName();
                }
                System.out.println(i + " | " + teamName);
            }
            // workload is worked out again from the ASSIGNED and IN_PROGRESS incidents
            for (RescueTeam t : fileTeams) {
                System.out.println(t);
            }

            IncidentManager loadedManager = new IncidentManager();
            loadedManager.loadData(fileTeams, fileIncidents);

            // saving straight back should leave the file the same
            fileManager.saveIncidents("data/incidents.csv", loadedManager.getAllIncidents());
            System.out.println("Incidents saved");
            fileManager.generateReport("data/report.txt", loadedManager.getAllIncidents());

            // a new incident should carry on from the last saved id
            Animal kingfisher = new Bird("Kingfisher", AnimalCondition.INJURED);
            Location canal = new Location("3 Canal Road", "Dehiwala", LocationRisk.LOW);
            RescueIncident newIncident = loadedManager.reportIncident(kingfisher, canal, reporter,
                    1, false, "Hit a window");
            System.out.println("New incident: " + newIncident);
            fileManager.saveIncidents("data/incidents_test.csv", loadedManager.getAllIncidents());
            System.out.println("Incidents with the new one saved to data/incidents_test.csv");

            fileManager.loadIncidents("data/missing.csv", fileTeams);
        } catch (FileOperationException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (InvalidInputException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}