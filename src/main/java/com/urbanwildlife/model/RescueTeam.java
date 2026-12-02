package com.urbanwildlife.model;

import com.urbanwildlife.enums.AnimalType;
import com.urbanwildlife.enums.TeamStatus;
import java.util.ArrayList;
import java.util.List;

public class RescueTeam {

    private String id;
    private String name;
    private List<TeamMember> members;
    private List<Equipment> equipment;
    private List<AnimalType> animalTypes;
    private TeamStatus status;
    private int maxIncidents;
    private int activeIncidents;

    public RescueTeam(String id, String name, int maxIncidents) {
        this.id = id;
        this.name = name;
        this.members = new ArrayList<>();
        this.equipment = new ArrayList<>();
        this.animalTypes = new ArrayList<>();
        this.status = TeamStatus.AVAILABLE;
        this.maxIncidents = maxIncidents;
        this.activeIncidents = 0;
    }

    public void addMember(TeamMember member) {
        members.add(member);
    }

    public void addEquipment(Equipment item) {
        equipment.add(item);
    }

    public void addAnimalType(AnimalType type) {
        animalTypes.add(type);
    }

    // checks if the team is trained for this type of animal
    public boolean canHandle(AnimalType type) {
        return animalTypes.contains(type);
    }

    // checks if at least one member in the team has this skill
    public boolean hasSkill(String skill) {
        for (TeamMember member : members) {
            if (member.hasSkill(skill)) {
                return true;
            }
        }
        return false;
    }

    // checks if the team can handle all the skills an animal needs
    public boolean hasAllSkills(List<String> requiredSkills) {
        for (String skill : requiredSkills) {
            if (!hasSkill(skill)) {
                return false;
            }
        }
        return true;
    }

    // checks if the team has this equipment
    public boolean hasEquipment(String equipmentName) {
        for (Equipment item : equipment) {
            if (item.getName().equalsIgnoreCase(equipmentName) && item.isAvailable()) {
                return true;
            }
        }
        return false;
    }

    // a team is available if it is not marked unavailable and still has space for another incident
    public boolean isAvailable() {
        return status != TeamStatus.UNAVAILABLE && activeIncidents < maxIncidents;
    }

    // called when the team gets a new incident
    public synchronized void addIncident() {
        activeIncidents++;
        // an unavailable team stays unavailable even if it is full
        if (activeIncidents >= maxIncidents && status != TeamStatus.UNAVAILABLE) {
            status = TeamStatus.ASSIGNED;
        }
    }

    // called when one of the team's incidents is completed
    public synchronized void finishIncident() {
        if (activeIncidents > 0) {
            activeIncidents--;
        }
        if (status == TeamStatus.ASSIGNED) {
            status = TeamStatus.AVAILABLE;
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<TeamMember> getMembers() {
        return members;
    }

    public List<Equipment> getEquipment() {
        return equipment;
    }

    public List<AnimalType> getAnimalTypes() {
        return animalTypes;
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }

    public int getActiveIncidents() {
        return activeIncidents;
    }

    public TeamStatus getStatus() {
        return status;
    }

    public void setStatus(TeamStatus status) {
        this.status = status;
    }

    // can only take one incident at a time
    public RescueTeam(String id, String name) {
        this(id, name, 1);
    }

    // checks the team has an id, a name and can take at least one incident
    public boolean hasValidDetails() {
        if (id == null || id.trim().isEmpty()) {
            return false;
        }
        if (name == null || name.trim().isEmpty()) {
            return false;
        }
        return maxIncidents >= 1;
    }

    @Override
    public String toString() {
        return id + " | " + name + " | " + members.size() + " members | "
                + activeIncidents + "/" + maxIncidents + " incidents | " + status;
    }
}