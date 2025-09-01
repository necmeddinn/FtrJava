package com.phyvision;

import com.phyvision.service.PythonIntegrationService;
import com.phyvision.util.PythonEnvironmentUtil;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

/**
 * Demo class showing how to use the Python integration
 */
public class PythonIntegrationDemo {
    
    public static void main(String[] args) {
        System.out.println("Python Integration Demo");
        System.out.println("======================");
        
        // Setup Python environment
        System.out.println("Setting up Python environment...");
        String pythonPath = PythonEnvironmentUtil.setupPythonEnvironment();
        
        if (pythonPath == null) {
            System.err.println("Failed to setup Python environment. Exiting.");
            return;
        }
        
        // Get path to pose_server.py
        Path scriptPath = Paths.get(System.getProperty("user.dir"), "src", "main", "python", "pose_server.py");
        
        // Create Python integration service
        PythonIntegrationService pythonService = new PythonIntegrationService(pythonPath, scriptPath.toString());
        
        try {
            // Start Python server
            System.out.println("Starting Python server...");
            if (!pythonService.startPythonServer()) {
                System.err.println("Failed to start Python server. Exiting.");
                return;
            }
            
            System.out.println("Python server started successfully.");
            
            // Start camera
            System.out.println("Starting camera...");
            if (!pythonService.startCamera()) {
                System.err.println("Failed to start camera. Exiting.");
                pythonService.stopPythonServer();
                return;
            }
            
            System.out.println("Camera started successfully.");
            
            // Menu for exercise selection
            Scanner scanner = new Scanner(System.in);
            boolean running = true;
            
            while (running) {
                System.out.println("\nExercise Selection:");
                System.out.println("1: Squat");
                System.out.println("2: Neck Flexion Extension");
                System.out.println("3: Shoulder Region");
                System.out.println("4: Arm Raise Lateral Front");
                System.out.println("5: Thoracic Extension");
                System.out.println("6: Lumbar Side Bending Flexion");
                System.out.println("7: Hip Abduction");
                System.out.println("8: Knee Flexion Extension");
                System.out.println("9: Leg Raise Straight Leg Raise");
                System.out.println("0: Abdominal Crunches");
                System.out.println("S: Shoulder Press");
                System.out.println("Q: Quit");
                
                System.out.print("Select an option: ");
                String input = scanner.nextLine().trim();
                
                if (input.equalsIgnoreCase("q")) {
                    running = false;
                    continue;
                }
                
                String exerciseType = mapInputToExerciseType(input);
                if (exerciseType == null) {
                    System.out.println("Invalid option. Please try again.");
                    continue;
                }
                
                // Detect pose
                System.out.println("Detecting pose for " + exerciseType + "...");
                String result = pythonService.detectPose(exerciseType);
                
                if (result != null) {
                    System.out.println("Result: " + result);
                } else {
                    System.out.println("Failed to detect pose.");
                }
                
                System.out.println("Press Enter to continue...");
                scanner.nextLine();
            }
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Clean up
            System.out.println("Stopping camera and Python server...");
            pythonService.stopCamera();
            pythonService.stopPythonServer();
            pythonService.shutdown();
            System.out.println("Demo finished.");
        }
    }
    
    /**
     * Map user input to exercise type
     * @param input User input
     * @return Exercise type or null if invalid
     */
    private static String mapInputToExerciseType(String input) {
        switch (input) {
            case "1":
                return "squat";
            case "2":
                return "neck_flexion_extension";
            case "3":
                return "shoulder_region";
            case "4":
                return "arm_raise_lateral_front";
            case "5":
                return "thoracic_extension";
            case "6":
                return "lumbar_side_bending_flexion";
            case "7":
                return "hip_abduction";
            case "8":
                return "knee_flexion_extension";
            case "9":
                return "leg_raise_straight_leg_raise";
            case "0":
                return "abdominal_crunches";
            case "s":
            case "S":
                return "shoulder_press";
            default:
                return null;
        }
    }
} 