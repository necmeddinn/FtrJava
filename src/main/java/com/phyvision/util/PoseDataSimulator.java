package com.phyvision.util;

import com.phyvision.model.Joint;
import com.phyvision.model.Pose;
import com.phyvision.model.Position2D;
import com.phyvision.model.Vector2D;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Utility class for simulating pose data for testing exercise detection.
 */
public class PoseDataSimulator {
    private static final Random random = new Random();
    
    /**
     * Creates a pose with all joints at default positions.
     * 
     * @return A default pose
     */
    public static Pose createDefaultPose() {
        Map<Integer, Joint> joints = new HashMap<>();
        
        // Head
        joints.put(Pose.NOSE, new Joint(new Position2D(0.0, -0.7), 0.9f));
        joints.put(Pose.LEFT_EYE_INNER, new Joint(new Position2D(-0.05, -0.75), 0.9f));
        joints.put(Pose.LEFT_EYE, new Joint(new Position2D(-0.1, -0.75), 0.9f));
        joints.put(Pose.LEFT_EYE_OUTER, new Joint(new Position2D(-0.15, -0.75), 0.9f));
        joints.put(Pose.RIGHT_EYE_INNER, new Joint(new Position2D(0.05, -0.75), 0.9f));
        joints.put(Pose.RIGHT_EYE, new Joint(new Position2D(0.1, -0.75), 0.9f));
        joints.put(Pose.RIGHT_EYE_OUTER, new Joint(new Position2D(0.15, -0.75), 0.9f));
        joints.put(Pose.LEFT_EAR, new Joint(new Position2D(-0.2, -0.7), 0.9f));
        joints.put(Pose.RIGHT_EAR, new Joint(new Position2D(0.2, -0.7), 0.9f));
        joints.put(Pose.MOUTH_LEFT, new Joint(new Position2D(-0.1, -0.65), 0.9f));
        joints.put(Pose.MOUTH_RIGHT, new Joint(new Position2D(0.1, -0.65), 0.9f));
        
        // Upper body
        joints.put(Pose.LEFT_SHOULDER, new Joint(new Position2D(-0.3, -0.5), 0.9f));
        joints.put(Pose.RIGHT_SHOULDER, new Joint(new Position2D(0.3, -0.5), 0.9f));
        joints.put(Pose.LEFT_ELBOW, new Joint(new Position2D(-0.45, -0.3), 0.9f));
        joints.put(Pose.RIGHT_ELBOW, new Joint(new Position2D(0.45, -0.3), 0.9f));
        joints.put(Pose.LEFT_WRIST, new Joint(new Position2D(-0.6, -0.1), 0.9f));
        joints.put(Pose.RIGHT_WRIST, new Joint(new Position2D(0.6, -0.1), 0.9f));
        joints.put(Pose.LEFT_PINKY, new Joint(new Position2D(-0.65, -0.05), 0.9f));
        joints.put(Pose.RIGHT_PINKY, new Joint(new Position2D(0.65, -0.05), 0.9f));
        joints.put(Pose.LEFT_INDEX, new Joint(new Position2D(-0.63, -0.05), 0.9f));
        joints.put(Pose.RIGHT_INDEX, new Joint(new Position2D(0.63, -0.05), 0.9f));
        joints.put(Pose.LEFT_THUMB, new Joint(new Position2D(-0.58, -0.08), 0.9f));
        joints.put(Pose.RIGHT_THUMB, new Joint(new Position2D(0.58, -0.08), 0.9f));
        
        // Lower body
        joints.put(Pose.LEFT_HIP, new Joint(new Position2D(-0.2, 0.0), 0.9f));
        joints.put(Pose.RIGHT_HIP, new Joint(new Position2D(0.2, 0.0), 0.9f));
        joints.put(Pose.LEFT_KNEE, new Joint(new Position2D(-0.2, 0.4), 0.9f));
        joints.put(Pose.RIGHT_KNEE, new Joint(new Position2D(0.2, 0.4), 0.9f));
        joints.put(Pose.LEFT_ANKLE, new Joint(new Position2D(-0.2, 0.8), 0.9f));
        joints.put(Pose.RIGHT_ANKLE, new Joint(new Position2D(0.2, 0.8), 0.9f));
        joints.put(Pose.LEFT_HEEL, new Joint(new Position2D(-0.2, 0.85), 0.9f));
        joints.put(Pose.RIGHT_HEEL, new Joint(new Position2D(0.2, 0.85), 0.9f));
        joints.put(Pose.LEFT_FOOT_INDEX, new Joint(new Position2D(-0.2, 0.85), 0.9f));
        joints.put(Pose.RIGHT_FOOT_INDEX, new Joint(new Position2D(0.2, 0.85), 0.9f));
        
        return new Pose(joints);
    }
    
    /**
     * Simulates a bicep curl exercise sequence.
     * 
     * @param isRightArm Whether to simulate the right arm (true) or left arm (false)
     * @param repetitions Number of repetitions to simulate
     * @return Array of poses representing the exercise sequence
     */
    public static Pose[] simulateBicepCurl(boolean isRightArm, int repetitions) {
        // Each repetition has 10 frames (5 for bending, 5 for extending)
        Pose[] poses = new Pose[repetitions * 10];
        
        for (int rep = 0; rep < repetitions; rep++) {
            // Create poses for bending phase
            for (int i = 0; i < 5; i++) {
                Pose pose = createDefaultPose();
                double bendPercentage = i / 4.0; // 0.0 to 1.0
                updateArmForBicepCurl(pose, isRightArm, bendPercentage);
                poses[rep * 10 + i] = pose;
            }
            
            // Create poses for extending phase
            for (int i = 0; i < 5; i++) {
                Pose pose = createDefaultPose();
                double bendPercentage = 1.0 - (i / 4.0); // 1.0 to 0.0
                updateArmForBicepCurl(pose, isRightArm, bendPercentage);
                poses[rep * 10 + 5 + i] = pose;
            }
        }
        
        return poses;
    }
    
    /**
     * Updates arm joint positions for a bicep curl at the specified bend percentage.
     * 
     * @param pose The pose to update
     * @param isRightArm Whether to update the right arm (true) or left arm (false)
     * @param bendPercentage How much the arm is bent (0.0 = straight, 1.0 = fully bent)
     */
    private static void updateArmForBicepCurl(Pose pose, boolean isRightArm, double bendPercentage) {
        int shoulderId = isRightArm ? Pose.RIGHT_SHOULDER : Pose.LEFT_SHOULDER;
        int elbowId = isRightArm ? Pose.RIGHT_ELBOW : Pose.LEFT_ELBOW;
        int wristId = isRightArm ? Pose.RIGHT_WRIST : Pose.LEFT_WRIST;
        
        Joint shoulder = pose.getJoint(shoulderId);
        Joint elbow = pose.getJoint(elbowId);
        
        // Calculate wrist position based on bend percentage
        double sign = isRightArm ? 1.0 : -1.0;
        double wristX = elbow.getPosition().getX() + sign * 0.15 * (1.0 - bendPercentage);
        double wristY = elbow.getPosition().getY() - 0.3 * bendPercentage;
        
        // Update wrist position
        pose.getJoints().put(wristId, new Joint(new Position2D(wristX, wristY), 0.9f));
        
        // Update hand joints
        updateHandJoints(pose, isRightArm, wristX, wristY);
        
        // Add some noise
        addNoise(pose, 0.01);
    }
    
    /**
     * Simulates a squat exercise sequence.
     * 
     * @param repetitions Number of repetitions to simulate
     * @return Array of poses representing the exercise sequence
     */
    public static Pose[] simulateSquat(int repetitions) {
        // Each repetition has 10 frames (5 for going down, 5 for going up)
        Pose[] poses = new Pose[repetitions * 10];
        
        for (int rep = 0; rep < repetitions; rep++) {
            // Create poses for downward phase
            for (int i = 0; i < 5; i++) {
                Pose pose = createDefaultPose();
                double squatPercentage = i / 4.0; // 0.0 to 1.0
                updateLegsForSquat(pose, squatPercentage);
                poses[rep * 10 + i] = pose;
            }
            
            // Create poses for upward phase
            for (int i = 0; i < 5; i++) {
                Pose pose = createDefaultPose();
                double squatPercentage = 1.0 - (i / 4.0); // 1.0 to 0.0
                updateLegsForSquat(pose, squatPercentage);
                poses[rep * 10 + 5 + i] = pose;
            }
        }
        
        return poses;
    }
    
    /**
     * Updates leg joint positions for a squat at the specified percentage.
     * 
     * @param pose The pose to update
     * @param squatPercentage How deep the squat is (0.0 = standing, 1.0 = full squat)
     */
    private static void updateLegsForSquat(Pose pose, double squatPercentage) {
        // Get hip joints (fixed position)
        Joint leftHip = pose.getJoint(Pose.LEFT_HIP);
        Joint rightHip = pose.getJoint(Pose.RIGHT_HIP);
        
        // Calculate knee positions
        double kneeY = leftHip.getPosition().getY() + 0.2 + 0.2 * squatPercentage;
        
        // Update knee positions
        pose.getJoints().put(Pose.LEFT_KNEE, new Joint(
                new Position2D(leftHip.getPosition().getX(), kneeY), 0.9f));
        pose.getJoints().put(Pose.RIGHT_KNEE, new Joint(
                new Position2D(rightHip.getPosition().getX(), kneeY), 0.9f));
        
        // Update ankle and foot positions (fixed)
        // No need to update as they remain in place during a squat
        
        // Lower the upper body slightly during the squat
        double bodyLowerAmount = 0.2 * squatPercentage;
        lowerUpperBody(pose, bodyLowerAmount);
        
        // Add some noise
        addNoise(pose, 0.01);
    }
    
    /**
     * Simulates a shoulder press exercise sequence.
     * 
     * @param repetitions Number of repetitions to simulate
     * @return Array of poses representing the exercise sequence
     */
    public static Pose[] simulateShoulderPress(int repetitions) {
        // Each repetition has 10 frames (5 for pushing up, 5 for lowering)
        Pose[] poses = new Pose[repetitions * 10];
        
        for (int rep = 0; rep < repetitions; rep++) {
            // Create poses for upward phase
            for (int i = 0; i < 5; i++) {
                Pose pose = createDefaultPose();
                double pressPercentage = i / 4.0; // 0.0 to 1.0
                updateArmsForShoulderPress(pose, pressPercentage);
                poses[rep * 10 + i] = pose;
            }
            
            // Create poses for downward phase
            for (int i = 0; i < 5; i++) {
                Pose pose = createDefaultPose();
                double pressPercentage = 1.0 - (i / 4.0); // 1.0 to 0.0
                updateArmsForShoulderPress(pose, pressPercentage);
                poses[rep * 10 + 5 + i] = pose;
            }
        }
        
        return poses;
    }
    
    /**
     * Updates arm joint positions for a shoulder press at the specified percentage.
     * 
     * @param pose The pose to update
     * @param pressPercentage How high the arms are pressed (0.0 = starting position, 1.0 = fully extended)
     */
    private static void updateArmsForShoulderPress(Pose pose, double pressPercentage) {
        // Get shoulder joints (fixed position)
        Joint leftShoulder = pose.getJoint(Pose.LEFT_SHOULDER);
        Joint rightShoulder = pose.getJoint(Pose.RIGHT_SHOULDER);
        
        // Calculate elbow positions
        double leftElbowX = leftShoulder.getPosition().getX() - 0.15;
        double rightElbowX = rightShoulder.getPosition().getX() + 0.15;
        double elbowY = leftShoulder.getPosition().getY() - 0.2 * (1.0 - pressPercentage);
        
        // Update elbow positions
        pose.getJoints().put(Pose.LEFT_ELBOW, new Joint(
                new Position2D(leftElbowX, elbowY), 0.9f));
        pose.getJoints().put(Pose.RIGHT_ELBOW, new Joint(
                new Position2D(rightElbowX, elbowY), 0.9f));
        
        // Calculate wrist positions
        double leftWristX = leftElbowX - 0.05 + 0.05 * pressPercentage;
        double rightWristX = rightElbowX + 0.05 - 0.05 * pressPercentage;
        double wristY = elbowY - 0.2 - 0.3 * pressPercentage;
        
        // Update wrist positions
        pose.getJoints().put(Pose.LEFT_WRIST, new Joint(
                new Position2D(leftWristX, wristY), 0.9f));
        pose.getJoints().put(Pose.RIGHT_WRIST, new Joint(
                new Position2D(rightWristX, wristY), 0.9f));
        
        // Update hand joints
        updateHandJoints(pose, false, leftWristX, wristY);
        updateHandJoints(pose, true, rightWristX, wristY);
        
        // Add some noise
        addNoise(pose, 0.01);
    }
    
    /**
     * Updates hand joint positions based on wrist position.
     * 
     * @param pose The pose to update
     * @param isRightHand Whether to update the right hand (true) or left hand (false)
     * @param wristX X coordinate of the wrist
     * @param wristY Y coordinate of the wrist
     */
    private static void updateHandJoints(Pose pose, boolean isRightHand, double wristX, double wristY) {
        double sign = isRightHand ? 1.0 : -1.0;
        
        int pinkyId = isRightHand ? Pose.RIGHT_PINKY : Pose.LEFT_PINKY;
        int indexId = isRightHand ? Pose.RIGHT_INDEX : Pose.LEFT_INDEX;
        int thumbId = isRightHand ? Pose.RIGHT_THUMB : Pose.LEFT_THUMB;
        
        pose.getJoints().put(pinkyId, new Joint(
                new Position2D(wristX + sign * 0.05, wristY - 0.05), 0.9f));
        pose.getJoints().put(indexId, new Joint(
                new Position2D(wristX + sign * 0.03, wristY - 0.05), 0.9f));
        pose.getJoints().put(thumbId, new Joint(
                new Position2D(wristX - sign * 0.02, wristY - 0.03), 0.9f));
    }
    
    /**
     * Lowers the upper body joints by the specified amount.
     * 
     * @param pose The pose to update
     * @param amount The amount to lower the joints by
     */
    private static void lowerUpperBody(Pose pose, double amount) {
        // Upper body joints to lower
        int[] upperBodyJoints = {
            Pose.NOSE, Pose.LEFT_EYE_INNER, Pose.LEFT_EYE, Pose.LEFT_EYE_OUTER,
            Pose.RIGHT_EYE_INNER, Pose.RIGHT_EYE, Pose.RIGHT_EYE_OUTER,
            Pose.LEFT_EAR, Pose.RIGHT_EAR, Pose.MOUTH_LEFT, Pose.MOUTH_RIGHT,
            Pose.LEFT_SHOULDER, Pose.RIGHT_SHOULDER, Pose.LEFT_ELBOW, Pose.RIGHT_ELBOW,
            Pose.LEFT_WRIST, Pose.RIGHT_WRIST, Pose.LEFT_PINKY, Pose.RIGHT_PINKY,
            Pose.LEFT_INDEX, Pose.RIGHT_INDEX, Pose.LEFT_THUMB, Pose.RIGHT_THUMB
        };
        
        for (int id : upperBodyJoints) {
            Joint joint = pose.getJoint(id);
            if (joint != null) {
                Position2D position = joint.getPosition();
                pose.getJoints().put(id, new Joint(
                        new Position2D(position.getX(), position.getY() + amount), 
                        joint.getVisibility()));
            }
        }
    }
    
    /**
     * Adds random noise to all joint positions.
     * 
     * @param pose The pose to update
     * @param maxNoise The maximum amount of noise to add
     */
    private static void addNoise(Pose pose, double maxNoise) {
        for (Map.Entry<Integer, Joint> entry : pose.getJoints().entrySet()) {
            int id = entry.getKey();
            Joint joint = entry.getValue();
            Position2D position = joint.getPosition();
            
            double noiseX = (random.nextDouble() * 2 - 1) * maxNoise;
            double noiseY = (random.nextDouble() * 2 - 1) * maxNoise;
            
            pose.getJoints().put(id, new Joint(
                    new Position2D(position.getX() + noiseX, position.getY() + noiseY), 
                    joint.getVisibility()));
        }
    }
} 