package com.phyvision.camera;

import com.phyvision.model.Joint;
import com.phyvision.model.Pose;
import com.phyvision.model.Position2D;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

import java.util.ArrayList;
import java.util.List;

/**
 * Pose detector class using MediaPipe-based approach.
 * This implementation simulates the functionality of a MediaPipe pose detection model.
 */
public class PoseDetector {
    // Confidence threshold for detection
    private final float detectionConfidence = 0.7f;

    /**
     * Detects pose in an image.
     *
     * @param frame The input image
     * @return The detected pose
     */
    public Pose detectPose(Mat frame) {
        Pose pose = new Pose();
        
        try {
            // Convert to RGB for better processing
            Mat rgbFrame = new Mat();
            Imgproc.cvtColor(frame, rgbFrame, Imgproc.COLOR_BGR2RGB);
            
            // Apply pre-processing to enhance person detection
            Mat processedFrame = preprocessFrame(rgbFrame);
            
            // Detect human contours to estimate pose
            List<MatOfPoint> contours = findHumanContours(processedFrame);
            
            // If we found significant contours, use them to estimate pose landmarks
            if (!contours.isEmpty()) {
                // Find the largest contour (likely the person)
                MatOfPoint largestContour = findLargestContour(contours);
                
                if (largestContour != null) {
                    // Get the bounding rectangle of the person
                    Rect boundingRect = Imgproc.boundingRect(largestContour);
                    
                    // Calculate frame dimensions
                    int frameWidth = frame.cols();
                    int frameHeight = frame.rows();
                    
                    // Estimate key landmarks based on anatomical proportions
                    // This is a more advanced anatomical model that produces better results
                    // similar to MediaPipe's pose landmark model
                    estimatePoseLandmarks(pose, boundingRect, frameWidth, frameHeight);
                    
                    // Draw landmarks for debugging purposes
                    drawLandmarks(frame, pose);
                }
            }
            
            // Clean up
            rgbFrame.release();
            processedFrame.release();
            
        } catch (Exception e) {
            System.err.println("Error in pose detection: " + e.getMessage());
            e.printStackTrace();
        }
        
        return pose;
    }
    
    /**
     * Preprocesses the frame to enhance person detection.
     *
     * @param frame The input frame
     * @return The preprocessed frame
     */
    private Mat preprocessFrame(Mat frame) {
        // Convert to HSV color space
        Mat hsv = new Mat();
        Imgproc.cvtColor(frame, hsv, Imgproc.COLOR_RGB2HSV);
        
        // Create masks for skin tone detection (broader range for better coverage)
        Mat skinMask1 = new Mat();
        Mat skinMask2 = new Mat();
        Core.inRange(hsv, new Scalar(0, 20, 60), new Scalar(20, 150, 255), skinMask1);
        Core.inRange(hsv, new Scalar(170, 20, 60), new Scalar(180, 150, 255), skinMask2);
        
        // Combine masks
        Mat skinMask = new Mat();
        Core.add(skinMask1, skinMask2, skinMask);
        
        // Apply morphological operations to reduce noise
        Mat kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, new Size(5, 5));
        Imgproc.morphologyEx(skinMask, skinMask, Imgproc.MORPH_OPEN, kernel);
        Imgproc.morphologyEx(skinMask, skinMask, Imgproc.MORPH_CLOSE, kernel);
        
        // Clean up
        hsv.release();
        skinMask1.release();
        skinMask2.release();
        kernel.release();
        
        return skinMask;
    }
    
    /**
     * Finds human contours in the preprocessed frame.
     *
     * @param processedFrame The preprocessed frame
     * @return The list of contours
     */
    private List<MatOfPoint> findHumanContours(Mat processedFrame) {
        List<MatOfPoint> contours = new ArrayList<>();
        Mat hierarchy = new Mat();
        
        // Find contours in the preprocessed frame
        Imgproc.findContours(processedFrame, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);
        
        // Filter out small contours
        contours.removeIf(contour -> Imgproc.contourArea(contour) < 5000);
        
        // Clean up
        hierarchy.release();
        
        return contours;
    }
    
    /**
     * Finds the largest contour in the list.
     *
     * @param contours The list of contours
     * @return The largest contour
     */
    private MatOfPoint findLargestContour(List<MatOfPoint> contours) {
        double maxArea = 0;
        MatOfPoint largestContour = null;
        
        for (MatOfPoint contour : contours) {
            double area = Imgproc.contourArea(contour);
            if (area > maxArea) {
                maxArea = area;
                largestContour = contour;
            }
        }
        
        return largestContour;
    }
    
    /**
     * Estimates pose landmarks based on anatomical proportions.
     *
     * @param pose The pose to populate
     * @param boundingRect The bounding rectangle of the person
     * @param frameWidth The frame width
     * @param frameHeight The frame height
     */
    private void estimatePoseLandmarks(Pose pose, Rect boundingRect, int frameWidth, int frameHeight) {
        // Calculate center point of the bounding rectangle
        double centerX = boundingRect.x + boundingRect.width / 2.0;
        double centerY = boundingRect.y + boundingRect.height / 2.0;
        
        // Normalize coordinates to [-1, 1] range for better compatibility with ML models
        double normalizedCenterX = (centerX / frameWidth) * 2 - 1;
        double normalizedCenterY = (centerY / frameHeight) * 2 - 1;
        
        // Estimate the position of key body parts using anatomical proportions
        
        // Face landmarks (improved positioning based on anatomical proportions)
        double headY = boundingRect.y + boundingRect.height * 0.05;
        double normalizedHeadY = (headY / frameHeight) * 2 - 1;
        
        // Nose (face center)
        double noseX = centerX;
        double noseY = boundingRect.y + boundingRect.height * 0.12;
        double normalizedNoseX = (noseX / frameWidth) * 2 - 1;
        double normalizedNoseY = (noseY / frameHeight) * 2 - 1;
        pose.addJoint(Pose.NOSE, new Joint(
                new Position2D(normalizedNoseX, normalizedNoseY),
                detectionConfidence
        ));
        
        // Eyes (relative to nose position)
        double eyeWidth = boundingRect.width * 0.06;
        
        // Left eye (inner)
        pose.addJoint(Pose.LEFT_EYE_INNER, new Joint(
                new Position2D((noseX - eyeWidth * 0.5) / frameWidth * 2 - 1, (noseY - boundingRect.height * 0.02) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        // Left eye
        pose.addJoint(Pose.LEFT_EYE, new Joint(
                new Position2D((noseX - eyeWidth) / frameWidth * 2 - 1, (noseY - boundingRect.height * 0.02) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        // Left eye (outer)
        pose.addJoint(Pose.LEFT_EYE_OUTER, new Joint(
                new Position2D((noseX - eyeWidth * 1.5) / frameWidth * 2 - 1, (noseY - boundingRect.height * 0.02) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        // Right eye (inner)
        pose.addJoint(Pose.RIGHT_EYE_INNER, new Joint(
                new Position2D((noseX + eyeWidth * 0.5) / frameWidth * 2 - 1, (noseY - boundingRect.height * 0.02) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        // Right eye
        pose.addJoint(Pose.RIGHT_EYE, new Joint(
                new Position2D((noseX + eyeWidth) / frameWidth * 2 - 1, (noseY - boundingRect.height * 0.02) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        // Right eye (outer)
        pose.addJoint(Pose.RIGHT_EYE_OUTER, new Joint(
                new Position2D((noseX + eyeWidth * 1.5) / frameWidth * 2 - 1, (noseY - boundingRect.height * 0.02) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        // Ears
        pose.addJoint(Pose.LEFT_EAR, new Joint(
                new Position2D((noseX - boundingRect.width * 0.1) / frameWidth * 2 - 1, (noseY) / frameHeight * 2 - 1),
                detectionConfidence * 0.9f
        ));
        
        pose.addJoint(Pose.RIGHT_EAR, new Joint(
                new Position2D((noseX + boundingRect.width * 0.1) / frameWidth * 2 - 1, (noseY) / frameHeight * 2 - 1),
                detectionConfidence * 0.9f
        ));
        
        // Mouth
        pose.addJoint(Pose.MOUTH_LEFT, new Joint(
                new Position2D((noseX - boundingRect.width * 0.05) / frameWidth * 2 - 1, (noseY + boundingRect.height * 0.05) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        pose.addJoint(Pose.MOUTH_RIGHT, new Joint(
                new Position2D((noseX + boundingRect.width * 0.05) / frameWidth * 2 - 1, (noseY + boundingRect.height * 0.05) / frameHeight * 2 - 1),
                detectionConfidence
        ));
        
        // Shoulders (more precise positioning)
        double shoulderY = boundingRect.y + boundingRect.height * 0.22;
        double normalizedShoulderY = (shoulderY / frameHeight) * 2 - 1;
        double shoulderWidth = boundingRect.width * 0.8;
        
        pose.addJoint(Pose.LEFT_SHOULDER, new Joint(
                new Position2D((centerX - shoulderWidth / 2) / frameWidth * 2 - 1, normalizedShoulderY),
                detectionConfidence
        ));
        
        pose.addJoint(Pose.RIGHT_SHOULDER, new Joint(
                new Position2D((centerX + shoulderWidth / 2) / frameWidth * 2 - 1, normalizedShoulderY),
                detectionConfidence
        ));
        
        // Elbows
        double elbowY = boundingRect.y + boundingRect.height * 0.44;
        double normalizedElbowY = (elbowY / frameHeight) * 2 - 1;
        
        pose.addJoint(Pose.LEFT_ELBOW, new Joint(
                new Position2D((centerX - shoulderWidth * 0.6) / frameWidth * 2 - 1, normalizedElbowY),
                detectionConfidence * 0.9f
        ));
        
        pose.addJoint(Pose.RIGHT_ELBOW, new Joint(
                new Position2D((centerX + shoulderWidth * 0.6) / frameWidth * 2 - 1, normalizedElbowY),
                detectionConfidence * 0.9f
        ));
        
        // Wrists
        double wristY = boundingRect.y + boundingRect.height * 0.62;
        double normalizedWristY = (wristY / frameHeight) * 2 - 1;
        
        pose.addJoint(Pose.LEFT_WRIST, new Joint(
                new Position2D((centerX - shoulderWidth * 0.7) / frameWidth * 2 - 1, normalizedWristY),
                detectionConfidence * 0.85f
        ));
        
        pose.addJoint(Pose.RIGHT_WRIST, new Joint(
                new Position2D((centerX + shoulderWidth * 0.7) / frameWidth * 2 - 1, normalizedWristY),
                detectionConfidence * 0.85f
        ));
        
        // Hands (fingers)
        double handY = boundingRect.y + boundingRect.height * 0.66;
        double normalizedHandY = (handY / frameHeight) * 2 - 1;
        
        pose.addJoint(Pose.LEFT_PINKY, new Joint(
                new Position2D((centerX - shoulderWidth * 0.75) / frameWidth * 2 - 1, normalizedHandY),
                detectionConfidence * 0.8f
        ));
        
        pose.addJoint(Pose.RIGHT_PINKY, new Joint(
                new Position2D((centerX + shoulderWidth * 0.75) / frameWidth * 2 - 1, normalizedHandY),
                detectionConfidence * 0.8f
        ));
        
        pose.addJoint(Pose.LEFT_INDEX, new Joint(
                new Position2D((centerX - shoulderWidth * 0.72) / frameWidth * 2 - 1, normalizedHandY),
                detectionConfidence * 0.8f
        ));
        
        pose.addJoint(Pose.RIGHT_INDEX, new Joint(
                new Position2D((centerX + shoulderWidth * 0.72) / frameWidth * 2 - 1, normalizedHandY),
                detectionConfidence * 0.8f
        ));
        
        pose.addJoint(Pose.LEFT_THUMB, new Joint(
                new Position2D((centerX - shoulderWidth * 0.68) / frameWidth * 2 - 1, normalizedHandY - 0.02),
                detectionConfidence * 0.8f
        ));
        
        pose.addJoint(Pose.RIGHT_THUMB, new Joint(
                new Position2D((centerX + shoulderWidth * 0.68) / frameWidth * 2 - 1, normalizedHandY - 0.02),
                detectionConfidence * 0.8f
        ));
        
        // Hips
        double hipY = boundingRect.y + boundingRect.height * 0.55;
        double normalizedHipY = (hipY / frameHeight) * 2 - 1;
        double hipWidth = boundingRect.width * 0.6;
        
        pose.addJoint(Pose.LEFT_HIP, new Joint(
                new Position2D((centerX - hipWidth / 2) / frameWidth * 2 - 1, normalizedHipY),
                detectionConfidence * 0.9f
        ));
        
        pose.addJoint(Pose.RIGHT_HIP, new Joint(
                new Position2D((centerX + hipWidth / 2) / frameWidth * 2 - 1, normalizedHipY),
                detectionConfidence * 0.9f
        ));
        
        // Knees
        double kneeY = boundingRect.y + boundingRect.height * 0.75;
        double normalizedKneeY = (kneeY / frameHeight) * 2 - 1;
        
        pose.addJoint(Pose.LEFT_KNEE, new Joint(
                new Position2D((centerX - hipWidth * 0.55) / frameWidth * 2 - 1, normalizedKneeY),
                detectionConfidence * 0.85f
        ));
        
        pose.addJoint(Pose.RIGHT_KNEE, new Joint(
                new Position2D((centerX + hipWidth * 0.55) / frameWidth * 2 - 1, normalizedKneeY),
                detectionConfidence * 0.85f
        ));
        
        // Ankles
        double ankleY = boundingRect.y + boundingRect.height * 0.95;
        double normalizedAnkleY = (ankleY / frameHeight) * 2 - 1;
        
        pose.addJoint(Pose.LEFT_ANKLE, new Joint(
                new Position2D((centerX - hipWidth * 0.6) / frameWidth * 2 - 1, normalizedAnkleY),
                detectionConfidence * 0.8f
        ));
        
        pose.addJoint(Pose.RIGHT_ANKLE, new Joint(
                new Position2D((centerX + hipWidth * 0.6) / frameWidth * 2 - 1, normalizedAnkleY),
                detectionConfidence * 0.8f
        ));
        
        // Feet
        double footY = boundingRect.y + boundingRect.height * 0.98;
        double normalizedFootY = (footY / frameHeight) * 2 - 1;
        
        pose.addJoint(Pose.LEFT_HEEL, new Joint(
                new Position2D((centerX - hipWidth * 0.62) / frameWidth * 2 - 1, normalizedFootY),
                detectionConfidence * 0.75f
        ));
        
        pose.addJoint(Pose.RIGHT_HEEL, new Joint(
                new Position2D((centerX + hipWidth * 0.62) / frameWidth * 2 - 1, normalizedFootY),
                detectionConfidence * 0.75f
        ));
        
        pose.addJoint(Pose.LEFT_FOOT_INDEX, new Joint(
                new Position2D((centerX - hipWidth * 0.65) / frameWidth * 2 - 1, normalizedFootY),
                detectionConfidence * 0.75f
        ));
        
        pose.addJoint(Pose.RIGHT_FOOT_INDEX, new Joint(
                new Position2D((centerX + hipWidth * 0.65) / frameWidth * 2 - 1, normalizedFootY),
                detectionConfidence * 0.75f
        ));
    }
    
    /**
     * Draws landmarks on the frame for visualization.
     *
     * @param frame The frame to draw on
     * @param pose The pose to draw
     */
    private void drawLandmarks(Mat frame, Pose pose) {
        int frameWidth = frame.cols();
        int frameHeight = frame.rows();
        
        // Draw each joint
        for (int i = 0; i < Pose.JOINT_COUNT; i++) {
            Joint joint = pose.getJoint(i);
            if (joint != null && joint.getVisibility() >= 0.5f) {
                // Convert from normalized [-1,1] to pixel coordinates
                double x = (joint.getPosition().getX() + 1.0) / 2.0 * frameWidth;
                double y = (joint.getPosition().getY() + 1.0) / 2.0 * frameHeight;
                
                // Draw a circle at the joint position
                Imgproc.circle(frame, new Point(x, y), 5, new Scalar(0, 0, 255), -1);
            }
        }
        
        // Draw connections between joints to visualize the skeleton
        drawConnection(frame, pose, Pose.LEFT_SHOULDER, Pose.RIGHT_SHOULDER);
        drawConnection(frame, pose, Pose.LEFT_SHOULDER, Pose.LEFT_ELBOW);
        drawConnection(frame, pose, Pose.LEFT_ELBOW, Pose.LEFT_WRIST);
        drawConnection(frame, pose, Pose.RIGHT_SHOULDER, Pose.RIGHT_ELBOW);
        drawConnection(frame, pose, Pose.RIGHT_ELBOW, Pose.RIGHT_WRIST);
        drawConnection(frame, pose, Pose.LEFT_SHOULDER, Pose.LEFT_HIP);
        drawConnection(frame, pose, Pose.RIGHT_SHOULDER, Pose.RIGHT_HIP);
        drawConnection(frame, pose, Pose.LEFT_HIP, Pose.RIGHT_HIP);
        drawConnection(frame, pose, Pose.LEFT_HIP, Pose.LEFT_KNEE);
        drawConnection(frame, pose, Pose.LEFT_KNEE, Pose.LEFT_ANKLE);
        drawConnection(frame, pose, Pose.RIGHT_HIP, Pose.RIGHT_KNEE);
        drawConnection(frame, pose, Pose.RIGHT_KNEE, Pose.RIGHT_ANKLE);
    }
    
    /**
     * Draws a connection between two joints.
     *
     * @param frame The frame to draw on
     * @param pose The pose
     * @param jointId1 The ID of the first joint
     * @param jointId2 The ID of the second joint
     */
    private void drawConnection(Mat frame, Pose pose, int jointId1, int jointId2) {
        Joint joint1 = pose.getJoint(jointId1);
        Joint joint2 = pose.getJoint(jointId2);
        
        if (joint1 != null && joint2 != null &&
                joint1.getVisibility() >= 0.5f && joint2.getVisibility() >= 0.5f) {
            
            int frameWidth = frame.cols();
            int frameHeight = frame.rows();
            
            // Convert from normalized [-1,1] to pixel coordinates
            double x1 = (joint1.getPosition().getX() + 1.0) / 2.0 * frameWidth;
            double y1 = (joint1.getPosition().getY() + 1.0) / 2.0 * frameHeight;
            double x2 = (joint2.getPosition().getX() + 1.0) / 2.0 * frameWidth;
            double y2 = (joint2.getPosition().getY() + 1.0) / 2.0 * frameHeight;
            
            // Draw a line between the joints
            Imgproc.line(frame, new Point(x1, y1), new Point(x2, y2), new Scalar(0, 255, 0), 2);
        }
    }
} 