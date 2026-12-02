package com.urbanwildlife;

import com.urbanwildlife.enums.AnimalCondition;
import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.LocationRisk;
import com.urbanwildlife.exceptions.InvalidInputException;
import com.urbanwildlife.exceptions.RescueSystemException;
import com.urbanwildlife.model.*;
import com.urbanwildlife.service.IncidentManager;
import java.util.List;

public class ConcurrencyTest {

    public static void main(String[] args) throws Exception {
        IncidentManager manager = new IncidentManager();

        // test 1: three reporters each report 5 incidents at the same time
        System.out.println("--- 3 reporters at the same time ---");
        Thread first = new Thread(new ReporterJob(manager, "Reporter 1"));
        Thread second = new Thread(new ReporterJob(manager, "Reporter 2"));
        Thread third = new Thread(new ReporterJob(manager, "Reporter 3"));
        first.start();
        second.start();
        third.start();

        // wait for all three threads to finish before checking
        first.join();
        second.join();
        third.join();

        List<RescueIncident> all = manager.getAllIncidents();
        System.out.println("Total incidents: " + all.size() + " (expected 15)");

        boolean duplicateFound = false;
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                if (all.get(i).getId().equals(all.get(j).getId())) {
                    System.out.println("Duplicate id found: " + all.get(i).getId());
                    duplicateFound = true;
                }
            }
        }
        if (!duplicateFound) {
            System.out.println("All incident ids are different");
        }

        // test 2: two coordinators try to assign the same incident at the same time
        System.out.println();
        System.out.println("--- 2 coordinators assigning the same incident ---");
        TeamMember nimal = new TeamMember("M001", "Nimal", "0771234567");
        nimal.addSkill("Bird Handling");
        nimal.addSkill("Tree Rescue");
        RescueTeam team = new RescueTeam("T001", "Alpha Team", 2);
        team.addAnimalType(AnimalType.BIRD);
        team.addMember(nimal);
        team.addEquipment(new Equipment("E002", "Bird Net"));
        manager.addTeam(team);

        Thread coordinator1 = new Thread(new AssignJob(manager, "INC001", team, "Coordinator 1"));
        Thread coordinator2 = new Thread(new AssignJob(manager, "INC001", team, "Coordinator 2"));
        coordinator1.start();
        coordinator2.start();
        coordinator1.join();
        coordinator2.join();

        // only one of them should have worked, so the team has 1 incident not 2
        System.out.println(team);
        System.out.println(manager.findIncident("INC001"));
    }

    // a job for a thread that reports 5 incidents
    static class ReporterJob implements Runnable {
        private IncidentManager manager;
        private String name;

        public ReporterJob(IncidentManager manager, String name) {
            this.manager = manager;
            this.name = name;
        }

        @Override
        public void run() {
            Location location = new Location("5 Park Road", "Colombo 05", LocationRisk.LOW);
            Reporter reporter = new Reporter("R001", "Saman", "0712223334");
            for (int i = 1; i <= 5; i++) {
                try {
                    Animal crow = new Bird("Crow", AnimalCondition.INJURED);
                    RescueIncident incident = manager.reportIncident(crow, location, reporter,
                            1, false, "");
                    System.out.println(name + " reported " + incident.getId());
                } catch (InvalidInputException e) {
                    System.out.println(name + " error: " + e.getMessage());
                }
            }
        }
    }

    // a job for a thread that tries to assign a team to an incident
    static class AssignJob implements Runnable {
        private IncidentManager manager;
        private String incidentId;
        private RescueTeam team;
        private String name;

        public AssignJob(IncidentManager manager, String incidentId, RescueTeam team, String name) {
            this.manager = manager;
            this.incidentId = incidentId;
            this.team = team;
            this.name = name;
        }

        @Override
        public void run() {
            try {
                manager.assignTeam(incidentId, team);
                System.out.println(name + " assigned " + team.getName() + " to " + incidentId);
            } catch (RescueSystemException e) {
                System.out.println(name + " failed: " + e.getMessage());
            }
        }
    }
}