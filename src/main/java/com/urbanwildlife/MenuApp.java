package com.urbanwildlife;

import com.urbanwildlife.enums.AnimalCondition;
import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.IncidentStatus;
import com.urbanwildlife.enums.LocationRisk;
import com.urbanwildlife.exceptions.FileOperationException;
import com.urbanwildlife.exceptions.RescueSystemException;
import com.urbanwildlife.model.Animal;
import com.urbanwildlife.model.Bird;
import com.urbanwildlife.model.Location;
import com.urbanwildlife.model.Mammal;
import com.urbanwildlife.model.OtherAnimal;
import com.urbanwildlife.model.Reporter;
import com.urbanwildlife.model.Reptile;
import com.urbanwildlife.model.RescueCoordinator;
import com.urbanwildlife.model.RescueIncident;
import com.urbanwildlife.model.RescueTeam;
import com.urbanwildlife.service.FileManager;
import com.urbanwildlife.service.IncidentManager;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

// console menu so a user can run the use cases by typing choices
public class MenuApp {

    private IncidentManager manager;
    private FileManager fileManager;
    private Scanner scanner;
    private RescueCoordinator coordinator;

    public static void main(String[] args) {
        MenuApp app = new MenuApp();
        app.start();
    }

    public MenuApp() {
        this.manager = new IncidentManager();
        this.fileManager = new FileManager();
        this.scanner = new Scanner(System.in);
        this.coordinator = new RescueCoordinator("C001", "Nimal Perera", "0771112223");
    }

    public void start() {
        System.out.println("Welcome to the Urban Wildlife Rescue System");
        System.out.println("Coordinator: " + coordinator.getName() + " (" + coordinator.getRole() + ")");
        System.out.println();
        loadData();

        boolean running = true;
        while (running) {
            showMenu();
            int choice = readChoice();
            if (choice == 1) {
                reportIncident();
            } else if (choice == 2) {
                viewIncident();
            } else if (choice == 3) {
                assessPriority();
            } else if (choice == 4) {
                searchAvailableTeams();
            } else if (choice == 5) {
                assignRescueTeam();
            } else if (choice == 6) {
                updateIncidentStatus();
            } else if (choice == 0) {
                running = false;
                System.out.println("Goodbye");
            } else {
                System.out.println("Error: Please choose a number from the menu");
            }
        }
    }

    private void showMenu() {
        System.out.println();
        System.out.println("=======================================");
        System.out.println("   Urban Wildlife Rescue System");
        System.out.println("=======================================");
        System.out.println("1. Report incident");
        System.out.println("2. View incident");
        System.out.println("3. Assess incident priority");
        System.out.println("4. Search available teams");
        System.out.println("5. Assign rescue team");
        System.out.println("6. Update incident status");
        System.out.println("0. Exit");
    }

    // UC11: load teams, members and incidents from the csv files
    private void loadData() {
        try {
            List<RescueTeam> teams = fileManager.loadTeams("data/teams.csv");
            fileManager.loadMembers("data/members.csv", teams);
            List<RescueIncident> incidents = fileManager.loadIncidents("data/incidents.csv", teams);
            manager = new IncidentManager();
            manager.loadData(teams, incidents);
            System.out.println("Data loaded.");
        } catch (FileOperationException e) {
            System.out.println("Error: " + e.getMessage());
            System.out.println("Starting with no saved data.");
            manager = new IncidentManager();
        }
    }

    // UC1: reporter enters the details and the system records the incident
    private void reportIncident() {
        System.out.println();
        System.out.println("--- Report incident ---");

        AnimalType type = readAnimalType("Enter animal type (BIRD, MAMMAL, REPTILE, OTHER): ");
        String species = readRequired("Enter species: ");
        AnimalCondition condition = readAnimalCondition();
        Animal animal = createAnimal(type, species, condition);

        String address = readRequired("Enter address: ");
        String area = readRequired("Enter area: ");
        LocationRisk risk = readLocationRisk();
        Location location = new Location(address, area, risk);

        String reporterId = readRequired("Enter reporter id: ");
        String reporterName = readRequired("Enter reporter name: ");
        String reporterPhone = readRequired("Enter reporter phone (10 digits): ");
        Reporter reporter = new Reporter(reporterId, reporterName, reporterPhone);

        int numberOfAnimals = readInt("Enter number of animals: ");
        boolean danger = askYesNo("Is there immediate danger?");
        System.out.print("Enter special requirements (or press Enter for none): ");
        String special = scanner.nextLine().trim();

        try {
            RescueIncident incident = manager.reportIncident(animal, location, reporter,
                    numberOfAnimals, danger, special);
            System.out.println("Incident " + incident.getId() + " recorded with priority "
                    + incident.getPriority() + " (score " + incident.getPriorityScore() + ")");
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC2: show all incidents, then the details of one the user picks
    private void viewIncident() {
        System.out.println();
        System.out.println("--- All incidents ---");
        List<RescueIncident> incidents = manager.getAllIncidents();
        if (incidents.isEmpty()) {
            System.out.println("No incidents have been recorded.");
            return;
        }
        for (RescueIncident incident : incidents) {
            System.out.println(incident);
        }

        String id = readRequired("Enter incident id: ");
        try {
            RescueIncident incident = manager.findIncident(id);
            printIncidentDetails(incident);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC3: work out the priority of an existing incident and show it
    private void assessPriority() {
        System.out.println();
        System.out.println("--- Assess incident priority ---");
        String id = readRequired("Enter incident id: ");
        try {
            RescueIncident incident = manager.assessPriority(id);
            System.out.println("Priority for " + incident.getId() + ": "
                    + incident.getPriority() + " (score " + incident.getPriorityScore() + ")");
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }


    // UC5: show teams that can take this incident
    private void searchAvailableTeams() {
        System.out.println();
        System.out.println("--- Search available teams ---");
        String id = readRequired("Enter incident id: ");
        try {
            List<RescueTeam> teams = manager.findTeamsForIncident(id);
            System.out.println("Suitable teams:");
            for (RescueTeam team : teams) {
                System.out.println(team);
            }
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC6: pick a waiting incident and give it to a suitable team
    private void assignRescueTeam() {
        System.out.println();
        System.out.println("--- Assign rescue team ---");
        System.out.println("Incidents waiting for a team:");
        List<RescueIncident> waiting = manager.getIncidentsByPriority();
        if (waiting.isEmpty()) {
            System.out.println("None");
        } else {
            for (RescueIncident incident : waiting) {
                System.out.println(incident + " | score " + incident.getPriorityScore());
            }
        }

        String incidentId = readRequired("Enter incident id: ");
        try {
            RescueIncident chosen = manager.findIncident(incidentId);
            if (chosen.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
                System.out.println("Error: Incident " + incidentId + " is not waiting for a team");
                return;
            }
            List<RescueTeam> teams = manager.findTeamsForIncident(incidentId);
            System.out.println("Suitable teams:");
            for (RescueTeam team : teams) {
                System.out.println(team);
            }

            String teamId = readRequired("Enter team id: ");
            RescueTeam team = manager.findTeam(teamId);
            if (!askYesNo("Assign " + team.getName() + " to " + incidentId + "?")) {
                System.out.println("Assignment cancelled.");
                return;
            }
            manager.assignTeam(incidentId, team);
            System.out.println("Assigned " + team.getName() + " to " + incidentId);
            System.out.println(manager.findIncident(incidentId));
            System.out.println(team);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC7: the coordinator moves an incident to IN_PROGRESS or COMPLETED
    private void updateIncidentStatus() {
        System.out.println();
        System.out.println("--- Update incident status ---");
        String id = readRequired("Enter incident id: ");
        try {
            RescueIncident incident = manager.findIncident(id);
            System.out.println("Current status: " + incident.getStatus());
            IncidentStatus newStatus = readIncidentStatus();
            if (!askYesNo("Change status to " + newStatus + "?")) {
                System.out.println("Status change cancelled.");
                return;
            }
            manager.updateStatus(id, newStatus);
            System.out.println("Status updated.");
            System.out.println(manager.findIncident(id));
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void printIncidentDetails(RescueIncident incident) {
        System.out.println("ID: " + incident.getId());
        System.out.println("Animal: " + incident.getAnimal().getSpecies()
                + " (" + incident.getAnimal().getType() + "), " + incident.getAnimal().getCondition());
        System.out.println("Number of animals: " + incident.getNumberOfAnimals());
        System.out.println("Location: " + incident.getLocation());
        System.out.println("Reporter: " + incident.getReporter().getName()
                + " (" + incident.getReporter().getPhone() + ")");
        System.out.println("Immediate danger: " + (incident.isImmediateDanger() ? "yes" : "no"));
        String special = incident.getSpecialRequirements();
        if (special == null || special.trim().isEmpty()) {
            special = "None";
        }
        System.out.println("Special requirements: " + special);
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        System.out.println("Reported: " + incident.getReportedTime().format(format));
        System.out.println("Status: " + incident.getStatus());
        System.out.println("Priority: " + incident.getPriority() + " (score " + incident.getPriorityScore() + ")");
        if (incident.getAssignedTeam() != null) {
            System.out.println("Team: " + incident.getAssignedTeam().getName()
                    + " (" + incident.getAssignedTeam().getId() + ")");
        } else {
            System.out.println("Team: No team yet");
        }
    }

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

    private int readChoice() {
        System.out.print("Enter your choice: ");
        String input = scanner.nextLine().trim();
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private String readRequired(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Error: This field cannot be empty");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Error: Please enter a number");
            }
        }
    }

    private boolean askYesNo(String prompt) {
        System.out.print(prompt + " (yes/no): ");
        String answer = scanner.nextLine().trim();
        return answer.equalsIgnoreCase("yes") || answer.equalsIgnoreCase("y");
    }

    private AnimalType readAnimalType(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim().toUpperCase();
            try {
                return AnimalType.valueOf(input);
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Type must be BIRD, MAMMAL, REPTILE or OTHER");
            }
        }
    }

    private AnimalCondition readAnimalCondition() {
        while (true) {
            System.out.print("Enter condition (INJURED, TRAPPED, DISPLACED, ABANDONED): ");
            String input = scanner.nextLine().trim().toUpperCase();
            try {
                return AnimalCondition.valueOf(input);
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Condition must be INJURED, TRAPPED, DISPLACED or ABANDONED");
            }
        }
    }

    private LocationRisk readLocationRisk() {
        while (true) {
            System.out.print("Enter location risk (LOW, MEDIUM, HIGH): ");
            String input = scanner.nextLine().trim().toUpperCase();
            try {
                return LocationRisk.valueOf(input);
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Risk must be LOW, MEDIUM or HIGH");
            }
        }
    }

    private IncidentStatus readIncidentStatus() {
        while (true) {
            System.out.print("Enter new status (IN_PROGRESS or COMPLETED): ");
            String input = scanner.nextLine().trim().toUpperCase();
            try {
                IncidentStatus status = IncidentStatus.valueOf(input);
                if (status == IncidentStatus.IN_PROGRESS || status == IncidentStatus.COMPLETED) {
                    return status;
                }
                System.out.println("Error: Status can only be changed to IN_PROGRESS or COMPLETED");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Status can only be changed to IN_PROGRESS or COMPLETED");
            }
        }
    }
}
