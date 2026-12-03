package com.urbanwildlife.service;

import com.urbanwildlife.exceptions.DuplicateIdException;
import com.urbanwildlife.exceptions.IncidentNotFoundException;
import com.urbanwildlife.exceptions.InvalidInputException;
import com.urbanwildlife.model.Animal;
import com.urbanwildlife.model.Location;
import com.urbanwildlife.model.Reporter;
import com.urbanwildlife.model.RescueIncident;
import com.urbanwildlife.model.RescueTeam;
import com.urbanwildlife.enums.IncidentStatus;
import com.urbanwildlife.enums.TeamStatus;
import com.urbanwildlife.exceptions.NoAvailableTeamException;
import com.urbanwildlife.exceptions.MissingEquipmentException;
import com.urbanwildlife.exceptions.TeamUnavailableException;
import java.util.ArrayList;
import java.util.List;

public class IncidentManager {

    private List<RescueIncident> incidents;
    private List<RescueTeam> teams;
    private PriorityCalculator calculator;
    private TeamMatcher matcher;
    private int nextIncidentNumber;


    public IncidentManager() {
        this.incidents = new ArrayList<>();
        this.teams = new ArrayList<>();
        this.calculator = new PriorityCalculator();
        this.nextIncidentNumber = 1;
        this.matcher = new TeamMatcher();
    }

    // adds a new team after checking its details and that the id is not used already
    public synchronized void addTeam(RescueTeam team) throws InvalidInputException, DuplicateIdException {
        if (!team.hasValidDetails()) {
            throw new InvalidInputException("Team needs an id, a name and a maximum of at least 1 incident");
        }
        for (RescueTeam existing : teams) {
            if (existing.getId().equalsIgnoreCase(team.getId())) {
                throw new DuplicateIdException("Team id " + team.getId() + " already exists");
            }
        }
        teams.add(team);
    }

    // creates a new incident with the next id and works out its priority
    public synchronized RescueIncident reportIncident(Animal animal, Location location, Reporter reporter,
                                         int numberOfAnimals, boolean immediateDanger,
                                         String specialRequirements) throws InvalidInputException {
        String id = String.format("INC%03d", nextIncidentNumber);
        RescueIncident incident = new RescueIncident(id, animal, location, reporter,
                numberOfAnimals, immediateDanger, specialRequirements);
        calculator.assessPriority(incident);
        incident.setStatus(IncidentStatus.PENDING_ASSIGNMENT);
        incidents.add(incident);
        nextIncidentNumber++;
        return incident;
    }

    public RescueIncident findIncident(String id) throws IncidentNotFoundException {
        for (RescueIncident incident : incidents) {
            if (incident.getId().equalsIgnoreCase(id)) {
                return incident;
            }
        }
        throw new IncidentNotFoundException("No incident found with id " + id);
    }

    public List<RescueIncident> getAllIncidents() {
        return incidents;
    }

    // gives the incidents still waiting for a team, highest priority score first
    public synchronized List<RescueIncident> getIncidentsByPriority() {
        List<RescueIncident> waiting = new ArrayList<>();
        for (RescueIncident incident : incidents) {
            if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                waiting.add(incident);
            }
        }

        // simple bubble sort by score, biggest first
        for (int i = 0; i < waiting.size() - 1; i++) {
            for (int j = 0; j < waiting.size() - 1 - i; j++) {
                if (waiting.get(j).getPriorityScore() < waiting.get(j + 1).getPriorityScore()) {
                    RescueIncident temp = waiting.get(j);
                    waiting.set(j, waiting.get(j + 1));
                    waiting.set(j + 1, temp);
                }
            }
        }
        return waiting;
    }

    // finds teams that are free and have the right skills for this incident
    public List<RescueTeam> findTeamsForIncident(String incidentId)
            throws IncidentNotFoundException, NoAvailableTeamException {
        RescueIncident incident = findIncident(incidentId);
        return matcher.findSuitableTeams(incident, teams);
    }

    // gives the incident to a team and updates both statuses
    public synchronized void assignTeam(String incidentId, RescueTeam team)
            throws IncidentNotFoundException, InvalidInputException,
            TeamUnavailableException, MissingEquipmentException {
        RescueIncident incident = findIncident(incidentId);

        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidInputException("Incident " + incidentId + " is not waiting for a team");
        }
        if (!team.isAvailable()) {
            throw new TeamUnavailableException(team.getName() + " is not available");
        }
        if (!matcher.isSuitable(incident, team)) {
            if (!team.canHandle(incident.getAnimal().getType())
                    || !team.hasAllSkills(incident.getAnimal().getRequiredSkills())) {
                throw new InvalidInputException(team.getName() + " cannot handle a "
                        + incident.getAnimal().getType() + " rescue");
            } else {
                throw new MissingEquipmentException(team.getName() + " does not have a "
                        + incident.getAnimal().getRequiredEquipment());
            }
        }

        incident.setAssignedTeam(team);
        incident.setStatus(IncidentStatus.ASSIGNED);
        team.addIncident();
    }

    // moves the incident to its next stage and frees the team when it is done
    public synchronized void updateStatus(String incidentId, IncidentStatus newStatus)
            throws IncidentNotFoundException, InvalidInputException {
        RescueIncident incident = findIncident(incidentId);
        IncidentStatus current = incident.getStatus();

        if (newStatus == IncidentStatus.IN_PROGRESS) {
            if (current != IncidentStatus.ASSIGNED) {
                throw new InvalidInputException("Incident " + incidentId + " must be assigned before it can start");
            }
            incident.setStatus(IncidentStatus.IN_PROGRESS);
        } else if (newStatus == IncidentStatus.COMPLETED) {
            if (current != IncidentStatus.IN_PROGRESS) {
                throw new InvalidInputException("Incident " + incidentId + " must be in progress before it can be completed");
            }
            incident.setStatus(IncidentStatus.COMPLETED);
            incident.getAssignedTeam().finishIncident();
        } else {
            throw new InvalidInputException("Status can only be changed to IN_PROGRESS or COMPLETED");
        }
    }

    // adds the teams and incidents loaded from the csv files
    public void loadData(List<RescueTeam> loadedTeams, List<RescueIncident> loadedIncidents) {
        for (RescueTeam team : loadedTeams) {
            teams.add(team);
        }
        for (RescueIncident incident : loadedIncidents) {
            incidents.add(incident);
            try {
                int number = Integer.parseInt(incident.getId().substring(3)); // "INC004" -> 4
                if (number >= nextIncidentNumber) {
                    nextIncidentNumber = number + 1;
                }
            } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
                System.out.println("Incident id " + incident.getId() + " is not in the INC000 format");
            }
        }
    }

    public List<RescueTeam> getAllTeams() {
        return teams;
    }

    public RescueTeam findTeam(String id) throws InvalidInputException {
        for (RescueTeam team : teams) {
            if (team.getId().equalsIgnoreCase(id)) {
                return team;
            }
        }
        throw new InvalidInputException("No team found with id " + id);
    }

    // incidents this team is or was assigned to
    public synchronized List<RescueIncident> getAssignedIncidents(RescueTeam team) {
        List<RescueIncident> assigned = new ArrayList<>();
        for (RescueIncident incident : incidents) {
            if (incident.getAssignedTeam() != null
                    && incident.getAssignedTeam().getId().equalsIgnoreCase(team.getId())) {
                assigned.add(incident);
            }
        }
        return assigned;
    }

    // works out the priority again and stores it on the incident
    public synchronized RescueIncident assessPriority(String incidentId)
            throws IncidentNotFoundException, InvalidInputException {
        RescueIncident incident = findIncident(incidentId);
        calculator.assessPriority(incident);
        return incident;
    }

    // a team can only update an incident that is assigned to it
    public synchronized void updateStatusByTeam(String incidentId, RescueTeam team,
                                                IncidentStatus newStatus)
            throws IncidentNotFoundException, InvalidInputException {
        RescueIncident incident = findIncident(incidentId);
        if (incident.getAssignedTeam() == null
                || !incident.getAssignedTeam().getId().equalsIgnoreCase(team.getId())) {
            throw new InvalidInputException("Incident " + incidentId + " is not assigned to " + team.getName());
        }
        updateStatus(incidentId, newStatus);
    }

    // marks a team available or unavailable
    public synchronized void updateTeamStatus(String teamId, TeamStatus newStatus)
            throws InvalidInputException {
        RescueTeam team = findTeam(teamId);
        if (newStatus != TeamStatus.AVAILABLE && newStatus != TeamStatus.UNAVAILABLE) {
            throw new InvalidInputException("Team status can only be changed to AVAILABLE or UNAVAILABLE");
        }
        if (newStatus == TeamStatus.AVAILABLE && team.getActiveIncidents() >= team.getMaxIncidents()) {
            team.setStatus(TeamStatus.ASSIGNED);
        } else {
            team.setStatus(newStatus);
        }
    }
}