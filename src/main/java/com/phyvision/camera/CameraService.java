package com.phyvision.camera;

import com.phyvision.model.Joint;
import com.phyvision.model.Pose;
import com.phyvision.model.Position2D;
import org.apache.commons.math3.geometry.euclidean.threed.Vector3D;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for camera operations and pose detection.
 */
public class CameraService {
    // OpenCV loading moved to Main class
    
    private VideoCapture camera;
    private PoseDetector poseDetector;
    private boolean isInitialized;
    
    /**
     * Class to hold a frame and its detected pose.
     */
    public static class FramePosePair {
        private final BufferedImage frame;
        private final Pose pose;
        
        /**
         * Creates a new frame-pose pair.
         *
         * @param frame The frame
         * @param pose The pose
         */
        public FramePosePair(BufferedImage frame, Pose pose) {
            this.frame = frame;
            this.pose = pose;
        }
        
        /**
         * Gets the frame.
         *
         * @return The frame
         */
        public BufferedImage getFrame() {
            return frame;
        }
        
        /**
         * Gets the pose.
         *
         * @return The pose
         */
        public Pose getPose() {
            return pose;
        }
    }
    
    /**
     * Creates a new camera service.
     */
    public CameraService() {
        // OpenCV loading moved to Main class
        this.poseDetector = new PoseDetector();
        this.isInitialized = false;
    }
    
    /**
     * Opens a camera device.
     *
     * @param deviceIndex The camera device index
     * @return true if the camera was opened successfully, false otherwise
     */
    public boolean openCamera(int deviceIndex) {
        try {
            if (camera != null && camera.isOpened()) {
                camera.release();
            }
            
            camera = new VideoCapture();
            if (!camera.open(deviceIndex)) {
                System.err.println("Error: Could not open camera with index " + deviceIndex);
                return false;
            }
            
            // Set camera resolution
            camera.set(Videoio.CAP_PROP_FRAME_WIDTH, 640);
            camera.set(Videoio.CAP_PROP_FRAME_HEIGHT, 480);
            
            // Wait for camera to initialize
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            // Check if camera is actually open and working
            Mat testFrame = new Mat();
            if (!camera.read(testFrame) || testFrame.empty()) {
                System.err.println("Error: Failed to read from camera");
                camera.release();
                return false;
            }
            
            isInitialized = true;
            System.out.println("Camera opened successfully");
            
            return true;
        } catch (Exception e) {
            System.err.println("Error opening camera: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Closes the camera.
     */
    public void closeCamera() {
        if (camera != null) {
            camera.release();
            camera = null;
        }
    }
    
    /**
     * Captures a frame from the camera and detects the pose.
     *
     * @return A frame-pose pair, or null if the frame could not be captured
     */
    public FramePosePair captureFrameAndDetectPose() {
        if (camera == null || !camera.isOpened()) {
            return null;
        }
        
        Mat frame = new Mat();
        if (!camera.read(frame)) {
            return null;
        }
        
        // Flip the frame horizontally for mirror effect
        Core.flip(frame, frame, 1);
        
        // Detect pose using the advanced PoseDetector
        Pose pose = poseDetector.detectPose(frame);
        
        // Convert Mat to BufferedImage
        BufferedImage image = matToBufferedImage(frame);
        
        return new FramePosePair(image, pose);
    }
    
    /**
     * Converts a Mat to a BufferedImage.
     *
     * @param mat The Mat to convert
     * @return The BufferedImage
     */
    private BufferedImage matToBufferedImage(Mat mat) {
        int type = BufferedImage.TYPE_3BYTE_BGR;
        if (mat.channels() == 1) {
            type = BufferedImage.TYPE_BYTE_GRAY;
        }
        
        int bufferSize = mat.channels() * mat.cols() * mat.rows();
        byte[] bytes = new byte[bufferSize];
        mat.get(0, 0, bytes);
        
        BufferedImage image = new BufferedImage(mat.cols(), mat.rows(), type);
        final byte[] targetPixels = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
        System.arraycopy(bytes, 0, targetPixels, 0, bytes.length);
        
        return image;
    }
    
    /**
     * Inner class for pose detection.
     */
    private static class PoseDetector {
        // In a real implementation, this would use a proper pose estimation model
        // like MoveNet, PoseNet, or OpenPose. For this demo, we'll simulate detection.
        
        /**
         * Initializes the pose detector.
         *
         * @return true if initialization was successful, false otherwise
         */
        public boolean initialize() {
            // In a real implementation, this would load the model
            return true;
        }
        
        /**
         * Detects a pose in an image.
         *
         * @param frame The input image
         * @return The detected pose
         */
        public Pose detectPose(Mat frame) {
            // In a real implementation, this would run inference on the model
            // For this demo, we'll simulate detection by tracking color regions
            
            Pose pose = new Pose();
            
            try {
                // Convert to HSV for better color detection
                Mat hsv = new Mat();
                Imgproc.cvtColor(frame, hsv, Imgproc.COLOR_BGR2HSV);
                
                // Detect skin color (simplified)
                Mat skinMask = new Mat();
                Core.inRange(hsv, new Scalar(0, 30, 60), new Scalar(20, 150, 255), skinMask);
                
                // Find contours
                List<MatOfPoint> contours = new ArrayList<>();
                Mat hierarchy = new Mat();
                Imgproc.findContours(skinMask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);
                
                // Find the largest contour (likely the person)
                double maxArea = 0;
                MatOfPoint largestContour = null;
                for (MatOfPoint contour : contours) {
                    double area = Imgproc.contourArea(contour);
                    if (area > maxArea) {
                        maxArea = area;
                        largestContour = contour;
                    }
                }
                
                if (largestContour != null) {
                    // Get bounding rect
                    Rect boundingRect = Imgproc.boundingRect(largestContour);
                    
                    // Estimate joint positions based on bounding rect
                    int frameWidth = frame.cols();
                    int frameHeight = frame.rows();
                    
                    // Normalize coordinates to [-1, 1] range
                    double centerX = boundingRect.x + boundingRect.width / 2.0;
                    double centerY = boundingRect.y + boundingRect.height / 2.0;
                    double normalizedCenterX = (centerX / frameWidth) * 2 - 1;
                    double normalizedCenterY = (centerY / frameHeight) * 2 - 1;
                    
                    // Estimate head position (top center of bounding rect)
                    double headX = boundingRect.x + boundingRect.width / 2.0;
                    double headY = boundingRect.y;
                    double normalizedHeadX = (headX / frameWidth) * 2 - 1;
                    double normalizedHeadY = (headY / frameHeight) * 2 - 1;
                    
                    // Add nose joint
                    pose.addJoint(Pose.NOSE, new Joint(
                            new Position2D(normalizedHeadX, normalizedHeadY),
                            0.9f // High confidence
                    ));
                    
                    // Estimate shoulder positions (upper part of bounding rect, 1/4 from top)
                    double shoulderY = boundingRect.y + boundingRect.height * 0.25;
                    double normalizedShoulderY = (shoulderY / frameHeight) * 2 - 1;
                    
                    // Left shoulder (right side of image)
                    double leftShoulderX = boundingRect.x + boundingRect.width * 0.25;
                    double normalizedLeftShoulderX = (leftShoulderX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.LEFT_SHOULDER, new Joint(
                            new Position2D(normalizedLeftShoulderX, normalizedShoulderY),
                            0.8f
                    ));
                    
                    // Right shoulder (left side of image)
                    double rightShoulderX = boundingRect.x + boundingRect.width * 0.75;
                    double normalizedRightShoulderX = (rightShoulderX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.RIGHT_SHOULDER, new Joint(
                            new Position2D(normalizedRightShoulderX, normalizedShoulderY),
                            0.8f
                    ));
                    
                    // Estimate elbow positions (middle part of bounding rect)
                    double elbowY = boundingRect.y + boundingRect.height * 0.5;
                    double normalizedElbowY = (elbowY / frameHeight) * 2 - 1;
                    
                    // Left elbow
                    double leftElbowX = boundingRect.x + boundingRect.width * 0.2;
                    double normalizedLeftElbowX = (leftElbowX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.LEFT_ELBOW, new Joint(
                            new Position2D(normalizedLeftElbowX, normalizedElbowY),
                            0.7f
                    ));
                    
                    // Right elbow
                    double rightElbowX = boundingRect.x + boundingRect.width * 0.8;
                    double normalizedRightElbowX = (rightElbowX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.RIGHT_ELBOW, new Joint(
                            new Position2D(normalizedRightElbowX, normalizedElbowY),
                            0.7f
                    ));
                    
                    // Estimate wrist positions (lower part of bounding rect)
                    double wristY = boundingRect.y + boundingRect.height * 0.75;
                    double normalizedWristY = (wristY / frameHeight) * 2 - 1;
                    
                    // Left wrist
                    double leftWristX = boundingRect.x + boundingRect.width * 0.15;
                    double normalizedLeftWristX = (leftWristX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.LEFT_WRIST, new Joint(
                            new Position2D(normalizedLeftWristX, normalizedWristY),
                            0.7f
                    ));
                    
                    // Right wrist
                    double rightWristX = boundingRect.x + boundingRect.width * 0.85;
                    double normalizedRightWristX = (rightWristX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.RIGHT_WRIST, new Joint(
                            new Position2D(normalizedRightWristX, normalizedWristY),
                            0.7f
                    ));
                    
                    // Estimate hip positions
                    double hipY = boundingRect.y + boundingRect.height * 0.65;
                    double normalizedHipY = (hipY / frameHeight) * 2 - 1;
                    
                    // Left hip
                    double leftHipX = boundingRect.x + boundingRect.width * 0.35;
                    double normalizedLeftHipX = (leftHipX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.LEFT_HIP, new Joint(
                            new Position2D(normalizedLeftHipX, normalizedHipY),
                            0.6f
                    ));
                    
                    // Right hip
                    double rightHipX = boundingRect.x + boundingRect.width * 0.65;
                    double normalizedRightHipX = (rightHipX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.RIGHT_HIP, new Joint(
                            new Position2D(normalizedRightHipX, normalizedHipY),
                            0.6f
                    ));
                    
                    // Estimate knee positions
                    double kneeY = boundingRect.y + boundingRect.height * 0.8;
                    double normalizedKneeY = (kneeY / frameHeight) * 2 - 1;
                    
                    // Left knee
                    double leftKneeX = boundingRect.x + boundingRect.width * 0.35;
                    double normalizedLeftKneeX = (leftKneeX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.LEFT_KNEE, new Joint(
                            new Position2D(normalizedLeftKneeX, normalizedKneeY),
                            0.6f
                    ));
                    
                    // Right knee
                    double rightKneeX = boundingRect.x + boundingRect.width * 0.65;
                    double normalizedRightKneeX = (rightKneeX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.RIGHT_KNEE, new Joint(
                            new Position2D(normalizedRightKneeX, normalizedKneeY),
                            0.6f
                    ));
                    
                    // Estimate ankle positions (bottom of bounding rect)
                    double ankleY = boundingRect.y + boundingRect.height * 0.95;
                    double normalizedAnkleY = (ankleY / frameHeight) * 2 - 1;
                    
                    // Left ankle
                    double leftAnkleX = boundingRect.x + boundingRect.width * 0.35;
                    double normalizedLeftAnkleX = (leftAnkleX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.LEFT_ANKLE, new Joint(
                            new Position2D(normalizedLeftAnkleX, normalizedAnkleY),
                            0.5f
                    ));
                    
                    // Right ankle
                    double rightAnkleX = boundingRect.x + boundingRect.width * 0.65;
                    double normalizedRightAnkleX = (rightAnkleX / frameWidth) * 2 - 1;
                    pose.addJoint(Pose.RIGHT_ANKLE, new Joint(
                            new Position2D(normalizedRightAnkleX, normalizedAnkleY),
                            0.5f
                    ));
                    
                    // Draw the detected joints on the frame for debugging
                    drawJoints(frame, pose);
                }
            } catch (Exception e) {
                System.err.println("Error detecting pose: " + e.getMessage());
            }
            
            return pose;
        }
        
        /**
         * Draws joints on the frame for debugging.
         *
         * @param frame The frame to draw on
         * @param pose The pose to draw
         */
        private void drawJoints(Mat frame, Pose pose) {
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
            
            // Draw connections between joints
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
} 