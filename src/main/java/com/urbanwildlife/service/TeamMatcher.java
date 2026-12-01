package com.urbanwildlife.service;

import com.urbanwildlife.exceptions.NoAvailableTeamException;
import com.urbanwildlife.model.Animal;
import com.urbanwildlife.model.RescueIncident;
import com.urbanwildlife.model.RescueTeam;
import java.util.ArrayList;
import java.util.List;

public class TeamMatcher {

    // returns all teams that are free and suitable for the incident
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, List<RescueTeam> teams)
            throws NoAvailableTeamException {
        List<RescueTeam> suitableTeams = new ArrayList<>();

        for (RescueTeam team : teams) {
            if (team.isAvailable() && isSuitable(incident, team)) {
                suitableTeams.add(team);
            }
        }

        if (suitableTeams.isEmpty()) {
            throw new NoAvailableTeamException("No available team has the skills and equipment for incident "
                    + incident.getId());
        }
        return suitableTeams;
    }

    // checks if a team can handle this animal and has the skills and equipment it needs
    public boolean isSuitable(RescueIncident incident, RescueTeam team) {
        Animal animal = incident.getAnimal();
        return team.canHandle(animal.getType())
                && team.hasAllSkills(animal.getRequiredSkills())
                && team.hasEquipment(animal.getRequiredEquipment());
    }
}