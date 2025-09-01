package com.phyvision.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Utility class for Python environment setup and management
 */
public class PythonEnvironmentUtil {
    private static final String VENV_DIR = "python_venv";
    private static final String[] REQUIRED_PACKAGES = {
            "mediapipe==0.10.7",
            "opencv-python==4.8.0.76",
            "numpy==1.24.3",
            "flask==2.3.3",
            "werkzeug==2.3.7"
    };
    
    /**
     * Check if Python is installed and return its path
     * @return Path to Python executable or null if not found
     */
    public static String findPythonPath() {
        String[] possibleCommands = {"python", "python3"};
        
        for (String cmd : possibleCommands) {
            try {
                ProcessBuilder processBuilder = new ProcessBuilder(cmd, "--version");
                Process process = processBuilder.start();
                
                if (process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() == 0) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                        String version = reader.readLine();
                        System.out.println("Found Python: " + version);
                        return cmd;
                    }
                }
            } catch (IOException | InterruptedException e) {
                // Try next command
            }
        }
        
        System.err.println("Python not found. Please install Python 3.8 or newer.");
        return null;
    }
    
    /**
     * Setup Python virtual environment and install required packages
     * @return Path to Python executable in the virtual environment or null if setup failed
     */
    public static String setupPythonEnvironment() {
        String pythonPath = findPythonPath();
        if (pythonPath == null) {
            return null;
        }
        
        Path venvPath = Paths.get(System.getProperty("user.dir"), VENV_DIR);
        File venvDir = venvPath.toFile();
        
        // Check if virtual environment already exists
        String venvPythonPath = getVenvPythonPath(venvPath);
        if (venvPythonPath != null) {
            System.out.println("Using existing Python virtual environment");
            return venvPythonPath;
        }
        
        // Create virtual environment
        try {
            System.out.println("Creating Python virtual environment...");
            ProcessBuilder processBuilder = new ProcessBuilder(pythonPath, "-m", "venv", venvDir.getAbsolutePath());
            Process process = processBuilder.start();
            
            if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
                System.err.println("Failed to create Python virtual environment");
                return null;
            }
            
            // Get path to Python in virtual environment
            venvPythonPath = getVenvPythonPath(venvPath);
            if (venvPythonPath == null) {
                System.err.println("Failed to locate Python in virtual environment");
                return null;
            }
            
            // Install required packages
            System.out.println("Installing required Python packages...");
            String pipPath = getPipPath(venvPath);
            if (pipPath == null) {
                System.err.println("Failed to locate pip in virtual environment");
                return null;
            }
            
            for (String packageSpec : REQUIRED_PACKAGES) {
                System.out.println("Installing " + packageSpec);
                processBuilder = new ProcessBuilder(pipPath, "install", packageSpec);
                process = processBuilder.start();
                
                // Capture and print output
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        System.out.println(line);
                    }
                }
                
                if (!process.waitFor(300, TimeUnit.SECONDS) || process.exitValue() != 0) {
                    System.err.println("Failed to install package: " + packageSpec);
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            System.err.println(line);
                        }
                    }
                    return null;
                }
            }
            
            System.out.println("Python environment setup complete");
            return venvPythonPath;
            
        } catch (IOException | InterruptedException e) {
            System.err.println("Error setting up Python environment: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Get path to Python executable in virtual environment
     * @param venvPath Path to virtual environment directory
     * @return Path to Python executable or null if not found
     */
    private static String getVenvPythonPath(Path venvPath) {
        Path pythonPath;
        if (isWindows()) {
            pythonPath = venvPath.resolve(Paths.get("Scripts", "python.exe"));
        } else {
            pythonPath = venvPath.resolve(Paths.get("bin", "python"));
        }
        
        return Files.exists(pythonPath) ? pythonPath.toString() : null;
    }
    
    /**
     * Get path to pip in virtual environment
     * @param venvPath Path to virtual environment directory
     * @return Path to pip executable or null if not found
     */
    private static String getPipPath(Path venvPath) {
        Path pipPath;
        if (isWindows()) {
            pipPath = venvPath.resolve(Paths.get("Scripts", "pip.exe"));
        } else {
            pipPath = venvPath.resolve(Paths.get("bin", "pip"));
        }
        
        return Files.exists(pipPath) ? pipPath.toString() : null;
    }
    
    /**
     * Check if running on Windows
     * @return True if running on Windows
     */
    private static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("win");
    }
    
    /**
     * Check if all required packages are installed in the virtual environment
     * @param venvPath Path to virtual environment
     * @return True if all required packages are installed
     */
    public static boolean checkRequiredPackages(Path venvPath) {
        String pipPath = getPipPath(venvPath);
        if (pipPath == null) {
            return false;
        }
        
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(pipPath, "list");
            Process process = processBuilder.start();
            
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }
            
            if (!process.waitFor(10, TimeUnit.SECONDS) || process.exitValue() != 0) {
                return false;
            }
            
            String installedPackages = output.toString().toLowerCase();
            return Arrays.stream(REQUIRED_PACKAGES)
                    .allMatch(pkg -> {
                        String packageName = pkg.split("==")[0].toLowerCase();
                        return installedPackages.contains(packageName);
                    });
            
        } catch (IOException | InterruptedException e) {
            System.err.println("Error checking required packages: " + e.getMessage());
            return false;
        }
    }
} 