# Urban Wildlife Rescue Coordination System

CM2601 Object Oriented Development - Individual Coursework

- Student name: H.T.V.S. Dharmadasa
- RGU ID: 2609857
- IIT ID: 20250269

## About
A Java console application for a wildlife rescue organisation. It records
animal rescue incidents, calculates a priority (Low, Medium, High or Critical),
finds suitable rescue teams and lets the coordinator assign them. Data is saved
in CSV files.

## Requirements
- Java JDK 11 or newer
- IntelliJ IDEA (optional)

## How to run (IntelliJ)
1. Open the urban-wildlife-rescue folder in IntelliJ.
2. Make sure the working directory is the project folder, so the data folder can be found.
3. Run one of these classes in src/main/java/com/urbanwildlife:
   - MenuApp - the main program with the console menu
   - Main - a short demo that runs the main features
   - ConcurrencyTest - tests the synchronized methods using threads

## How to run (command line)
From the project folder:
```
javac -d out src/main/java/com/urbanwildlife/*.java src/main/java/com/urbanwildlife/*/*.java
java -cp out com.urbanwildlife.MenuApp
```

## Menu options
1. Report incident
2. View incident
3. Assess incident priority
4. Register rescue team
5. Search available teams
6. Assign rescue team
7. Update incident status
8. Generate rescue report
9. View assigned incidents
10. Update incident status (rescue team)
11. Update team status
12. Load data from CSV
0. Exit

## Project structure
- model - Person, Animal and their subclasses, RescueIncident, RescueTeam, Equipment, Location
- service - IncidentManager, PriorityCalculator, TeamMatcher, FileManager
- enums - AnimalType, AnimalCondition, IncidentStatus, LocationRisk, PriorityLevel, TeamStatus
- exceptions - custom exceptions such as InvalidInputException and DuplicateIdException

## Data files (data folder)
- teams.csv - rescue teams and their equipment
- members.csv - team members
- incidents.csv - reported incidents
- report.txt - created by option 8

The program loads these files when it starts and saves changes back to them.
