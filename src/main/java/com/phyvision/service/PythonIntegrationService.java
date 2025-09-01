package com.phyvision.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.Map;

/**
 * Service for integrating with Python scripts for pose detection and exercise analysis
 */
public class PythonIntegrationService {
    private Process pythonServerProcess;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final String pythonPath;
    private final String scriptPath;
    private final int serverPort = 5001; // Custom Flask port (avoiding macOS AirPlay conflict)
    private boolean isServerRunning = false;
    
    /**
     * Constructor that initializes the service with default paths
     */
    public PythonIntegrationService() {
        // Default paths - adjust if needed
        this.pythonPath = "python";
        this.scriptPath = Paths.get(System.getProperty("user.dir"), "src", "main", "python", "pose_server.py").toString();
    }
    
    /**
     * Constructor with custom paths
     * @param pythonPath Path to Python executable
     * @param scriptPath Path to Python script
     */
    public PythonIntegrationService(String pythonPath, String scriptPath) {
        this.pythonPath = pythonPath;
        this.scriptPath = scriptPath;
    }
    
    /**
     * Start the Python Flask server
     * @return True if server started successfully
     */
    public boolean startPythonServer() {
        if (isServerRunning) {
            System.out.println("Python server is already running");
            return true;
        }
        
        try {
            // Check if the script exists
            Path scriptFile = Paths.get(scriptPath);
            if (!Files.exists(scriptFile)) {
                System.err.println("Python script not found: " + scriptPath);
                return false;
            }
            
            System.out.println("Starting Python server with:");
            System.out.println("Python path: " + pythonPath);
            System.out.println("Script path: " + scriptPath);
            
            // Add current directory to environment variables to help Python find modules
            ProcessBuilder processBuilder = new ProcessBuilder(pythonPath, scriptPath);
            processBuilder.redirectErrorStream(true);
            
            // Set working directory to the script's directory
            processBuilder.directory(scriptFile.getParent().toFile());
            
            // Use environment variables from the current process and add to them
            Map<String, String> env = processBuilder.environment();
            env.put("PYTHONUNBUFFERED", "1"); // Ensure Python output is not buffered
            
            System.out.println("Starting Python process...");
            pythonServerProcess = processBuilder.start();
            
            // Read the output in a separate thread with more detailed logging
            CompletableFuture.runAsync(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(pythonServerProcess.getInputStream()))) {
                    String line;
                    System.out.println("Python server output log:");
                    while ((line = reader.readLine()) != null) {
                        System.out.println("Python server: " + line);
                        // Check for error patterns in the output
                        if (line.toLowerCase().contains("error") || 
                            line.toLowerCase().contains("exception") || 
                            line.toLowerCase().contains("traceback")) {
                            System.err.println("Potential error detected in Python output: " + line);
                        }
                    }
                } catch (IOException e) {
                    System.err.println("Error reading Python server output: " + e.getMessage());
                    e.printStackTrace();
                }
            }, executorService);
            
            System.out.println("Waiting for server to start...");
            // Wait for server to start
            boolean serverStarted = waitForServerToStart();
            isServerRunning = serverStarted;
            
            if (!serverStarted) {
                // If server didn't start, check if process is still running
                if (pythonServerProcess.isAlive()) {
                    System.err.println("Python process is running but server didn't start properly.");
                    
                    // Check if process has exited with an error
                    try {
                        int exitCode = pythonServerProcess.exitValue();
                        System.err.println("Python process exited with code: " + exitCode);
                    } catch (IllegalThreadStateException e) {
                        // Process is still running
                        System.err.println("Python process is still running but not responding.");
                        pythonServerProcess.destroyForcibly();
                    }
                } else {
                    System.err.println("Python process has terminated unexpectedly.");
                }
            }
            
            return serverStarted;
            
        } catch (IOException e) {
            System.err.println("Error starting Python server: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Stop the Python Flask server
     */
    public void stopPythonServer() {
        if (pythonServerProcess != null && pythonServerProcess.isAlive()) {
            try {
                // Try to stop gracefully by calling the stop API
                stopServerViaApi();
                
                // Give it some time to shut down
                if (!pythonServerProcess.waitFor(5, TimeUnit.SECONDS)) {
                    // Force shutdown if it doesn't respond
                    pythonServerProcess.destroyForcibly();
                }
                
                isServerRunning = false;
                System.out.println("Python server stopped");
            } catch (Exception e) {
                System.err.println("Error stopping Python server: " + e.getMessage());
            }
        }
    }
    
    /**
     * Call the API to start camera
     * @return True if successful
     */
    public boolean startCamera() {
        return sendPostRequest("http://localhost:" + serverPort + "/api/start", "{}");
    }
    
    /**
     * Call the API to stop camera
     * @return True if successful
     */
    public boolean stopCamera() {
        return sendPostRequest("http://localhost:" + serverPort + "/api/stop", "{}");
    }
    
    /**
     * Detect pose with a specific exercise type
     * @param exerciseType The type of exercise to analyze
     * @return JSON response from the server
     */
    public String detectPose(String exerciseType) {
        String jsonBody = "{\"exercise_type\":\"" + exerciseType + "\"}";
        return sendPostRequestWithResponse("http://localhost:" + serverPort + "/api/detect", jsonBody);
    }
    
    /**
     * Get the video feed URL
     * @return URL for the video feed
     */
    public String getVideoFeedUrl() {
        return "http://localhost:" + serverPort + "/video_feed";
    }
    
    /**
     * Wait for the server to start by polling the endpoint
     * @return True if server started within timeout
     */
    private boolean waitForServerToStart() {
        final int maxAttempts = 30;
        final int waitTimeMs = 500;
        
        System.out.println("Checking if server is running at http://localhost:" + serverPort);
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            try {
                URL url = new URL("http://localhost:" + serverPort);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(1000);
                
                System.out.println("Attempt " + (attempt + 1) + " of " + maxAttempts + " to connect to server...");
                int responseCode = connection.getResponseCode();
                
                // Accept both 200 OK and 404 Not Found as valid responses
                // 404 is valid because the root endpoint might not be defined in the Flask app,
                // but if we get a response, the server is running
                if (responseCode == 200 || responseCode == 404) {
                    System.out.println("Python server started successfully (HTTP " + responseCode + ")");
                    
                    // Give the server a moment to fully initialize
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    
                    return true;
                } else {
                    System.out.println("Server responded with HTTP " + responseCode);
                }
            } catch (IOException e) {
                // Server not ready yet
                System.out.println("Connection attempt " + (attempt + 1) + " failed: " + e.getMessage());
                
                // Check if the process is still running
                if (pythonServerProcess != null && !pythonServerProcess.isAlive()) {
                    System.err.println("Python process has terminated during startup.");
                    return false;
                }
            }
            
            try {
                Thread.sleep(waitTimeMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Thread interrupted while waiting for server to start");
                return false;
            }
        }
        
        System.err.println("Timed out waiting for Python server to start after " + (maxAttempts * waitTimeMs / 1000.0) + " seconds");
        return false;
    }
    
    /**
     * Stop the server via API call
     */
    private void stopServerViaApi() {
        sendPostRequest("http://localhost:" + serverPort + "/api/stop", "{}");
    }
    
    /**
     * Send a POST request to the server
     * @param urlString URL to send request to
     * @param jsonBody JSON body to send
     * @return True if successful
     */
    private boolean sendPostRequest(String urlString, String jsonBody) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);
            
            connection.getOutputStream().write(jsonBody.getBytes());
            int responseCode = connection.getResponseCode();
            
            return responseCode == 200;
        } catch (IOException e) {
            System.err.println("Error sending POST request: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Send a POST request and get response as string
     * @param urlString URL to send request to
     * @param jsonBody JSON body to send
     * @return Response as string or null if failed
     */
    private String sendPostRequestWithResponse(String urlString, String jsonBody) {
        try {
            System.out.println("Sending request to: " + urlString);
            System.out.println("Request body: " + jsonBody);
            
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setConnectTimeout(5000); // 5 saniye bağlantı zaman aşımı
            connection.setReadTimeout(10000); // 10 saniye okuma zaman aşımı
            connection.setDoOutput(true);
            
            connection.getOutputStream().write(jsonBody.getBytes());
            int responseCode = connection.getResponseCode();
            System.out.println("Response code: " + responseCode);
            
            if (responseCode == 200) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    String responseStr = response.toString();
                    System.out.println("Received response: " + responseStr);
                    return responseStr;
                }
            } else {
                // Hata durumunda error stream'den yanıtı oku
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getErrorStream()))) {
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    System.err.println("Error response: " + errorResponse.toString());
                }
                return null;
            }
        } catch (IOException e) {
            System.err.println("Error sending POST request to " + urlString + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Clean up resources
     */
    public void shutdown() {
        stopPythonServer();
        executorService.shutdownNow();
    }
} 