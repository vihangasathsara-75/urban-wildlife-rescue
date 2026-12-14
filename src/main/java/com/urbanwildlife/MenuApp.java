package com.urbanwildlife;

import com.urbanwildlife.enums.AnimalCondition;
import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.IncidentStatus;
import com.urbanwildlife.enums.LocationRisk;
import com.urbanwildlife.enums.TeamStatus;
import com.urbanwildlife.exceptions.FileOperationException;
import com.urbanwildlife.exceptions.RescueSystemException;
import com.urbanwildlife.model.Animal;
import com.urbanwildlife.model.Bird;
import com.urbanwildlife.model.Equipment;
import com.urbanwildlife.model.Location;
import com.urbanwildlife.model.Mammal;
import com.urbanwildlife.model.OtherAnimal;
import com.urbanwildlife.model.Reporter;
import com.urbanwildlife.model.Reptile;
import com.urbanwildlife.model.RescueCoordinator;
import com.urbanwildlife.model.RescueIncident;
import com.urbanwildlife.model.RescueTeam;
import com.urbanwildlife.model.TeamMember;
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
                registerTeam();
            } else if (choice == 5) {
                searchAvailableTeams();
            } else if (choice == 6) {
                assignRescueTeam();
            } else if (choice == 7) {
                updateIncidentStatus();
            } else if (choice == 8) {
                generateReport();
            } else if (choice == 9) {
                viewAssignedIncidents();
            } else if (choice == 10) {
                updateStatusByTeam();
            } else if (choice == 11) {
                updateTeamStatus();
            } else if (choice == 12) {
                reloadData();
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
        System.out.println("4. Register rescue team");
        System.out.println("5. Search available teams");
        System.out.println("6. Assign rescue team");
        System.out.println("7. Update incident status");
        System.out.println("8. Generate rescue report");
        System.out.println("9. View assigned incidents");
        System.out.println("10. Update incident status (rescue team)");
        System.out.println("11. Update team status");
        System.out.println("12. Load data from CSV");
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
        String reporterPhone = readPhone("Enter reporter phone (10 digits): ");
        Reporter reporter = new Reporter(reporterId, reporterName, reporterPhone);

        int numberOfAnimals = readIntInRange("Enter number of animals: ", 1, 50);
        boolean danger = askYesNo("Is there immediate danger?");
        String special = readOptional("Enter special requirements (or press Enter for none): ");

        try {
            RescueIncident incident = manager.reportIncident(animal, location, reporter,
                    numberOfAnimals, danger, special);
            saveAll();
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

    // UC4: register a new team and save it to the csv files
    private void registerTeam() {
        System.out.println();
        System.out.println("--- Register rescue team ---");
        String id = readRequired("Enter team id: ");
        String name = readRequired("Enter team name: ");
        int maxIncidents = readIntInRange("Enter maximum incidents at one time: ", 1, 10);

        RescueTeam team = new RescueTeam(id, name, maxIncidents);
        addAnimalTypesToTeam(team);
        addEquipmentToTeam(team);
        addMembersToTeam(team);

        System.out.print("Enter starting status (AVAILABLE or UNAVAILABLE): ");
        String statusText = scanner.nextLine().trim().toUpperCase();
        if (!statusText.isEmpty()) {
            try {
                TeamStatus status = TeamStatus.valueOf(statusText);
                if (status == TeamStatus.UNAVAILABLE) {
                    team.setStatus(status);
                } else if (status != TeamStatus.AVAILABLE) {
                    System.out.println("Error: Status must be AVAILABLE or UNAVAILABLE. Using AVAILABLE.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Status must be AVAILABLE or UNAVAILABLE. Using AVAILABLE.");
            }
        }

        try {
            manager.addTeam(team);
            saveAll();
            System.out.println("Team registered: " + team);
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
            saveAll();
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
            saveAll();
            System.out.println("Status updated.");
            System.out.println(manager.findIncident(id));
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC8: print the report and save it to data/report.txt
    private void generateReport() {
        System.out.println();
        System.out.println("--- Generate rescue report ---");
        try {
            fileManager.generateReport("data/report.txt", manager.getAllIncidents());
        } catch (FileOperationException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC9: show the incidents assigned to a team, then details of one if asked
    private void viewAssignedIncidents() {
        System.out.println();
        System.out.println("--- View assigned incidents ---");
        listTeams();
        String teamId = readRequired("Enter team id: ");
        try {
            RescueTeam team = manager.findTeam(teamId);
            List<RescueIncident> assigned = manager.getAssignedIncidents(team);
            if (assigned.isEmpty()) {
                System.out.println("No incidents are assigned to " + team.getName() + ".");
                return;
            }
            System.out.println("Incidents for " + team.getName() + ":");
            for (RescueIncident incident : assigned) {
                System.out.println(incident);
            }

            System.out.print("Enter incident id for more details (or press Enter to go back): ");
            String incidentId = scanner.nextLine().trim();
            if (incidentId.isEmpty()) {
                return;
            }
            RescueIncident selected = manager.findIncident(incidentId);
            if (selected.getAssignedTeam() == null
                    || !selected.getAssignedTeam().getId().equalsIgnoreCase(team.getId())) {
                System.out.println("Error: Incident " + incidentId + " is not assigned to " + team.getName());
                return;
            }
            printIncidentDetails(selected);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC10: a rescue team updates the status of one of its own incidents
    private void updateStatusByTeam() {
        System.out.println();
        System.out.println("--- Update incident status (rescue team) ---");
        listTeams();
        String teamId = readRequired("Enter team id: ");
        try {
            RescueTeam team = manager.findTeam(teamId);
            List<RescueIncident> assigned = manager.getAssignedIncidents(team);
            if (assigned.isEmpty()) {
                System.out.println("No incidents are assigned to " + team.getName() + ".");
                return;
            }
            System.out.println("Incidents for " + team.getName() + ":");
            for (RescueIncident incident : assigned) {
                System.out.println(incident);
            }

            String incidentId = readRequired("Enter incident id: ");
            RescueIncident incident = manager.findIncident(incidentId);
            System.out.println("Current status: " + incident.getStatus());
            IncidentStatus newStatus = readIncidentStatus();
            if (!askYesNo("Change status to " + newStatus + "?")) {
                System.out.println("Status change cancelled.");
                return;
            }
            manager.updateStatusByTeam(incidentId, team, newStatus);
            saveAll();
            System.out.println("Status updated.");
            System.out.println(manager.findIncident(incidentId));
            System.out.println(team);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // marks a team available or unavailable, for example if they are off duty
    private void updateTeamStatus() {
        System.out.println();
        System.out.println("--- Update team status ---");
        listTeams();
        String teamId = readRequired("Enter team id: ");
        try {
            RescueTeam team = manager.findTeam(teamId);
            System.out.println("Current status: " + team.getStatus());
            TeamStatus newStatus = readTeamStatus();
            manager.updateTeamStatus(teamId, newStatus);
            saveAll();
            System.out.println("Team status is now " + team.getStatus());
            System.out.println(team);
        } catch (RescueSystemException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // UC11 from the menu: load the csv files again, replacing what is in memory
    private void reloadData() {
        System.out.println();
        System.out.println("--- Load data from CSV ---");
        if (!askYesNo("This replaces what is in memory with the saved files. Continue?")) {
            System.out.println("Load cancelled.");
            return;
        }
        loadData();
    }

    // writes teams, members and incidents back to the csv files
    private void saveAll() {
        try {
            fileManager.saveTeams("data/teams.csv", manager.getAllTeams());
            fileManager.saveMembers("data/members.csv", manager.getAllTeams());
            fileManager.saveIncidents("data/incidents.csv", manager.getAllIncidents());
            System.out.println("Changes saved.");
        } catch (FileOperationException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void listTeams() {
        List<RescueTeam> teams = manager.getAllTeams();
        if (teams.isEmpty()) {
            System.out.println("No teams are registered.");
            return;
        }
        for (RescueTeam team : teams) {
            System.out.println(team);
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

    private void addAnimalTypesToTeam(RescueTeam team) {
        System.out.println("Add the animal types this team can handle.");
        boolean added = false;
        while (true) {
            System.out.print("Enter animal type (BIRD, MAMMAL, REPTILE, OTHER, or done): ");
            String input = scanner.nextLine().trim().toUpperCase();
            if (input.equals("DONE") || (input.isEmpty() && added)) {
                if (!added) {
                    System.out.println("Error: Please add at least one animal type");
                    continue;
                }
                return;
            }
            if (input.isEmpty()) {
                System.out.println("Error: Please add at least one animal type");
                continue;
            }
            try {
                team.addAnimalType(AnimalType.valueOf(input));
                added = true;
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Type must be BIRD, MAMMAL, REPTILE or OTHER");
            }
        }
    }

    private void addEquipmentToTeam(RescueTeam team) {
        System.out.println("Add the team's equipment.");
        while (true) {
            String itemId = readOptional("Enter equipment id (or done): ");
            if (itemId.equalsIgnoreCase("done") || itemId.isEmpty()) {
                return;
            }
            String itemName = readRequired("Enter equipment name: ");
            team.addEquipment(new Equipment(itemId, itemName));
        }
    }

    private void addMembersToTeam(RescueTeam team) {
        System.out.println("Add the team's members.");
        while (true) {
            if (!askYesNo("Add a member?")) {
                return;
            }
            String memberId = readRequired("Enter member id: ");
            String memberName = readRequired("Enter member name: ");
            String phone = readPhone("Enter member phone (10 digits): ");
            TeamMember member = new TeamMember(memberId, memberName, phone);
            while (true) {
                String skill = readOptional("Enter skill (or done): ");
                if (skill.equalsIgnoreCase("done") || skill.isEmpty()) {
                    break;
                }
                member.addSkill(skill);
            }
            team.addMember(member);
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
            if (input.isEmpty()) {
                System.out.println("Error: This field cannot be empty");
            } else if (input.contains(",")) {
                System.out.println("Error: Please do not use commas");
            } else {
                return input;
            }
        }
    }

    // like readRequired but empty input is allowed
    private String readOptional(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.contains(",")) {
                System.out.println("Error: Please do not use commas");
            } else {
                return input;
            }
        }
    }

    // asks again until the phone is exactly 10 digits
    private String readPhone(String prompt) {
        while (true) {
            String phone = readRequired(prompt);
            if (phone.matches("[0-9]{10}")) {
                return phone;
            }
            System.out.println("Error: Phone number must be 10 digits");
        }
    }

    // asks again until the user enters a whole number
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

    // asks again until the number is between min and max
    private int readIntInRange(String prompt, int min, int max) {
        while (true) {
            int number = readInt(prompt);
            if (number >= min && number <= max) {
                return number;
            }
            System.out.println("Error: Please enter a number from " + min + " to " + max);
        }
    }

    private boolean askYesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (yes/no): ");
            String answer = scanner.nextLine().trim();
            if (answer.equalsIgnoreCase("yes") || answer.equalsIgnoreCase("y")) {
                return true;
            } else if (answer.equalsIgnoreCase("no") || answer.equalsIgnoreCase("n")) {
                return false;
            } else {
                System.out.println("Error: Please type yes or no");
            }
        }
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

    private TeamStatus readTeamStatus() {
        while (true) {
            System.out.print("Enter new status (AVAILABLE or UNAVAILABLE): ");
            String input = scanner.nextLine().trim().toUpperCase();
            try {
                TeamStatus status = TeamStatus.valueOf(input);
                if (status == TeamStatus.AVAILABLE || status == TeamStatus.UNAVAILABLE) {
                    return status;
                }
                System.out.println("Error: Status must be AVAILABLE or UNAVAILABLE");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: Status must be AVAILABLE or UNAVAILABLE");
            }
        }
    }
}
