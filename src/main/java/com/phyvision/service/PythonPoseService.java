package com.phyvision.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phyvision.model.ExerciseResult;
import com.phyvision.model.User;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Service for communicating with the Python pose detection server.
 */
public class PythonPoseService {
    private static final String SERVER_URL = "http://localhost:5001";
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;
    
    private boolean isConnected = false;
    
    /**
     * Creates a new Python pose service.
     */
    public PythonPoseService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }
    
    /**
     * Starts the camera on the Python server.
     *
     * @return True if the camera was started successfully, false otherwise.
     */
    public boolean startCamera() {
        try {
            System.out.println("Starting camera through Python server at " + SERVER_URL);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SERVER_URL + "/api/start"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .timeout(Duration.ofSeconds(15)) // Increase timeout
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("Camera start response: " + response.statusCode() + " - " + response.body());
            
            if (response.statusCode() == 200) {
                JsonNode jsonNode = objectMapper.readTree(response.body());
                String status = jsonNode.get("status").asText();
                isConnected = "success".equals(status);
                if (isConnected) {
                    System.out.println("Camera started successfully");
                } else {
                    System.err.println("Camera start failed: " + jsonNode.get("message").asText());
                }
                return isConnected;
            }
            
            System.err.println("Camera start failed with status code: " + response.statusCode());
            return false;
        } catch (Exception e) {
            System.err.println("Error starting camera: " + e.getMessage());
            e.printStackTrace();
            isConnected = false;
            return false;
        }
    }
    
    /**
     * Stops the camera on the Python server.
     *
     * @return True if the camera was stopped successfully, false otherwise.
     */
    public boolean stopCamera() {
        try {
            System.out.println("Stopping camera through Python server");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SERVER_URL + "/api/stop"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .timeout(Duration.ofSeconds(10))
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("Camera stop response: " + response.statusCode());
            
            if (response.statusCode() == 200) {
                JsonNode jsonNode = objectMapper.readTree(response.body());
                String status = jsonNode.get("status").asText();
                isConnected = false;
                return "success".equals(status);
            }
            
            return false;
        } catch (Exception e) {
            System.err.println("Error stopping camera: " + e.getMessage());
            e.printStackTrace();
            isConnected = false;
            return false;
        }
    }
    
    /**
     * Detects pose in the current camera frame.
     *
     * @param exerciseType The type of exercise to detect.
     * @return A CompletableFuture that will contain the result of the pose detection.
     */
    public CompletableFuture<PoseDetectionResult> detectPoseAsync(String exerciseType) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                System.out.println("Detecting pose for exercise: " + exerciseType);
                String requestBody = String.format("{\"exercise_type\": \"%s\"}", exerciseType);
                
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(SERVER_URL + "/api/detect"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                        .timeout(Duration.ofSeconds(10))
                        .build();
                
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                System.out.println("Pose detection response: " + response.statusCode());
                
                if (response.statusCode() == 200) {
                    JsonNode jsonNode = objectMapper.readTree(response.body());
                    String status = jsonNode.get("status").asText();
                    
                    if ("success".equals(status) || "warning".equals(status)) {
                        try {
                            // Parse the frame
                            String frameBase64 = jsonNode.get("frame").asText();
                            byte[] frameBytes = Base64.getDecoder().decode(frameBase64);
                            BufferedImage image = ImageIO.read(new ByteArrayInputStream(frameBytes));
                            
                            // Parse the result
                            JsonNode resultNode = jsonNode.get("result");
                            boolean isCorrect = resultNode.get("is_correct").asBoolean();
                            String message = resultNode.get("message").asText();
                            
                            // Parse the stats
                            JsonNode statsNode = jsonNode.get("stats");
                            int totalAttempts = statsNode.get("total_attempts").asInt();
                            int correctAttempts = statsNode.get("correct_attempts").asInt();
                            double accuracy = statsNode.get("accuracy").asDouble();
                            
                            System.out.println("Pose detection successful: " + message);
                            
                            return new PoseDetectionResult(
                                    true,
                                    image,
                                    isCorrect,
                                    message,
                                    totalAttempts,
                                    correctAttempts,
                                    accuracy
                            );
                        } catch (Exception e) {
                            System.err.println("Error processing pose detection response: " + e.getMessage());
                            e.printStackTrace();
                            return new PoseDetectionResult(false, null, false, "Error processing response: " + e.getMessage(), 0, 0, 0);
                        }
                    } else {
                        System.err.println("Pose detection failed: " + jsonNode.get("message").asText());
                    }
                } else {
                    System.err.println("Pose detection failed with status code: " + response.statusCode());
                }
                
                return new PoseDetectionResult(false, null, false, "Failed to detect pose", 0, 0, 0);
            } catch (Exception e) {
                System.err.println("Error detecting pose: " + e.getMessage());
                e.printStackTrace();
                return new PoseDetectionResult(false, null, false, e.getMessage(), 0, 0, 0);
            }
        });
    }
    
    /**
     * Saves exercise data to the server.
     *
     * @param user The user who performed the exercise.
     * @param exerciseType The type of exercise.
     * @param repetitions The number of repetitions.
     * @param correctRepetitions The number of correct repetitions.
     * @return True if the data was saved successfully, false otherwise.
     */
    public boolean saveExerciseData(User user, String exerciseType, int repetitions, int correctRepetitions) {
        try {
            String requestBody = String.format(
                    "{\"user_id\": \"%s\", \"exercise_type\": \"%s\", \"repetitions\": %d, \"correct_repetitions\": %d}",
                    user.getId(), exerciseType, repetitions, correctRepetitions
            );
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SERVER_URL + "/api/save_exercise"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                JsonNode jsonNode = objectMapper.readTree(response.body());
                String status = jsonNode.get("status").asText();
                return "success".equals(status);
            }
            
            return false;
        } catch (Exception e) {
            System.err.println("Error saving exercise data: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Gets exercise data for a user.
     *
     * @param user The user to get exercise data for.
     * @return A list of exercise results.
     */
    public List<ExerciseResult> getExerciseData(User user) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SERVER_URL + "/api/get_exercises?user_id=" + user.getId()))
                    .GET()
                    .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                JsonNode jsonNode = objectMapper.readTree(response.body());
                
                if ("success".equals(jsonNode.get("status").asText())) {
                    JsonNode exercisesNode = jsonNode.get("exercises");
                    List<ExerciseResult> results = new ArrayList<>();
                    
                    for (JsonNode exerciseNode : exercisesNode) {
                        String exerciseType = exerciseNode.get("exercise_type").asText();
                        String date = exerciseNode.get("date").asText();
                        int repetitions = exerciseNode.get("repetitions").asInt();
                        int correctRepetitions = exerciseNode.get("correct_repetitions").asInt();
                        double accuracy = exerciseNode.get("accuracy").asDouble();
                        
                        results.add(new ExerciseResult(
                                user,
                                exerciseType,
                                date,
                                repetitions,
                                correctRepetitions,
                                accuracy
                        ));
                    }
                    
                    return results;
                }
            }
            
            return new ArrayList<>();
        } catch (Exception e) {
            System.err.println("Error getting exercise data: " + e.getMessage());
            return new ArrayList<>();
        }
    }
    
    /**
     * Checks if the service is connected to the Python server.
     *
     * @return True if connected, false otherwise.
     */
    public boolean isConnected() {
        return isConnected;
    }
    
    /**
     * Result of a pose detection operation.
     */
    public static class PoseDetectionResult {
        private final boolean success;
        private final BufferedImage image;
        private final boolean isCorrect;
        private final String message;
        private final int totalAttempts;
        private final int correctAttempts;
        private final double accuracy;
        
        public PoseDetectionResult(boolean success, BufferedImage image, boolean isCorrect, String message,
                                  int totalAttempts, int correctAttempts, double accuracy) {
            this.success = success;
            this.image = image;
            this.isCorrect = isCorrect;
            this.message = message;
            this.totalAttempts = totalAttempts;
            this.correctAttempts = correctAttempts;
            this.accuracy = accuracy;
        }
        
        public boolean isSuccess() {
            return success;
        }
        
        public BufferedImage getImage() {
            return image;
        }
        
        public boolean isCorrect() {
            return isCorrect;
        }
        
        public String getMessage() {
            return message;
        }
        
        public int getTotalAttempts() {
            return totalAttempts;
        }
        
        public int getCorrectAttempts() {
            return correctAttempts;
        }
        
        public double getAccuracy() {
            return accuracy;
        }
    }
} 