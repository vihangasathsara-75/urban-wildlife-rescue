package com.urbanwildlife;

import com.urbanwildlife.enums.AnimalCondition;
import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.IncidentStatus;
import com.urbanwildlife.enums.LocationRisk;
import com.urbanwildlife.enums.TeamStatus;
import com.urbanwildlife.exceptions.FileOperationException;
import com.urbanwildlife.exceptions.IncidentNotFoundException;
import com.urbanwildlife.exceptions.InvalidInputException;
import com.urbanwildlife.exceptions.MissingEquipmentException;
import com.urbanwildlife.exceptions.NoAvailableTeamException;
import com.urbanwildlife.exceptions.RescueSystemException;
import com.urbanwildlife.exceptions.TeamUnavailableException;
import com.urbanwildlife.model.*;
import com.urbanwildlife.service.FileManager;
import com.urbanwildlife.service.IncidentManager;
import java.util.List;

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
        try {
            manager.addTeam(team);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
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
        } catch (TeamUnavailableException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (MissingEquipmentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // a snake - no team can handle reptiles yet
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

        // testing a location with no address
        try {
            Location noAddress = new Location("", "Colombo 03", LocationRisk.MEDIUM);
            manager.reportIncident(new Bird("Crow", AnimalCondition.INJURED), noAddress, reporter,
                    1, false, "");
        } catch (InvalidInputException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // testing a phone number that is too short
        try {
            Reporter badPhone = new Reporter("R002", "Kamala", "07123");
            manager.reportIncident(new Bird("Crow", AnimalCondition.INJURED), location, badPhone,
                    1, false, "");
        } catch (InvalidInputException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // testing teams that should not be assigned
        System.out.println();
        System.out.println("--- Assigning unsuitable teams ---");
        TeamMember ruwan = new TeamMember("M003", "Ruwan", "0765554443");
        ruwan.addSkill("Reptile Handling");
        ruwan.addSkill("Safe Capture");
        RescueTeam reptileTeam = new RescueTeam("T002", "Reptile Squad"); // can take 1 incident
        reptileTeam.addAnimalType(AnimalType.REPTILE);
        reptileTeam.addMember(ruwan);
        reptileTeam.addEquipment(new Equipment("E003", "Snake Hook"));

        TeamMember dilani = new TeamMember("M004", "Dilani", "0718889990");
        dilani.addSkill("Bird Handling");
        dilani.addSkill("Tree Rescue");
        RescueTeam nightTeam = new RescueTeam("T003", "Night Owls", 2);
        nightTeam.addAnimalType(AnimalType.BIRD);
        nightTeam.addMember(dilani);
        nightTeam.addEquipment(new Equipment("E005", "Torch")); // no bird net
        nightTeam.setStatus(TeamStatus.UNAVAILABLE);

        try {
            manager.addTeam(reptileTeam);
            manager.addTeam(nightTeam);
            // a team with an id that is already used
            manager.addTeam(new RescueTeam("T001", "Copy Team", 1));
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }

        RescueIncident pigeon = null;
        try {
            pigeon = manager.reportIncident(new Bird("Pigeon", AnimalCondition.INJURED), location, reporter,
                    1, false, "Caught in a net");
            System.out.println(pigeon);
        } catch (InvalidInputException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // a bird given to the reptile team
        try {
            manager.assignTeam(pigeon.getId(), reptileTeam);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // a team that is marked unavailable
        try {
            manager.assignTeam(pigeon.getId(), nightTeam);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }

        // the same team when it is available again, but it has no bird net
        nightTeam.setStatus(TeamStatus.AVAILABLE);
        try {
            manager.assignTeam(pigeon.getId(), nightTeam);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
        System.out.println(pigeon);

        // incidents waiting for a team, most urgent first
        System.out.println();
        System.out.println("--- Waiting incidents (by priority) ---");
        for (RescueIncident waiting : manager.getIncidentsByPriority()) {
            System.out.println(waiting + " | score " + waiting.getPriorityScore());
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