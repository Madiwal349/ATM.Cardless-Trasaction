
package com.example.faceatm.service;

import java.io.File;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.MatVector;
import org.bytedeco.opencv.opencv_core.RectVector;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_face.LBPHFaceRecognizer;
import org.bytedeco.opencv.opencv_objdetect.CascadeClassifier;

import static org.bytedeco.opencv.global.opencv_core.*;
import static org.bytedeco.opencv.global.opencv_imgcodecs.*;
import static org.bytedeco.opencv.global.opencv_imgproc.*;

@Service
public class FaceRecognitionService {

    private static final String DATA_FOLDER = "face-data";

    private static final String CASCADE_FILE =
            "haarcascade_frontalface_default.xml";

    private static final String MODEL_FILE =
            DATA_FOLDER + File.separator + "face-model.yml";

    private static final double FACE_THRESHOLD = 100.0;

    private static final int FACE_WIDTH = 200;
    private static final int FACE_HEIGHT = 200;

    // ==========================================
    // INITIALIZATION
    // ==========================================

    public FaceRecognitionService() {

        try {

            Files.createDirectories(Paths.get(DATA_FOLDER));

            System.out.println(
                    "FACE RECOGNITION INITIALIZING");

            System.out.println(
                    "Face data folder: " +
                    Paths.get(DATA_FOLDER).toAbsolutePath());

            trainModel();

        } catch (Exception e) {

            System.err.println(
                    "Face initialization failed");

            e.printStackTrace();
        }
    }

    // ==========================================
    // CONVERT IMAGE
    // ==========================================

    private Mat convertImage(byte[] imageBytes) {

        if (imageBytes == null || imageBytes.length == 0) {
            return null;
        }

        Mat raw = new Mat(
                1,
                imageBytes.length,
                CV_8UC1);

        raw.data().put(imageBytes);

        Mat image = imdecode(raw, IMREAD_COLOR);

        raw.close();

        return image;
    }

    // ==========================================
    // IMPROVED FACE DETECTION
    // ==========================================

    private RectVector detectFaces(Mat gray)
            throws Exception {

        File cascadeFile = new File(CASCADE_FILE);

        if (!cascadeFile.exists()) {

            throw new Exception(
                    "Cascade file not found: " +
                    cascadeFile.getAbsolutePath());
        }

        CascadeClassifier detector =
                new CascadeClassifier(CASCADE_FILE);

        if (detector.empty()) {

            detector.close();

            throw new Exception(
                    "Unable to load face detector");
        }

        RectVector faces = new RectVector();

        // UPDATED FACE DETECTION SETTINGS

        detector.detectMultiScale(
                gray,
                faces,
                1.1,
                6,
                0,
                new Size(100, 100),
                new Size()
        );

        System.out.println(
                "Detected faces: " + faces.size());

        detector.close();

        return faces;
    }

    // ==========================================
    // EXTRACT SINGLE FACE
    // ==========================================

    private Mat extractFace(byte[] imageBytes)
            throws Exception {

        Mat image = convertImage(imageBytes);

        if (image == null || image.empty()) {

            System.out.println("Invalid image");

            return null;
        }

        Mat gray = new Mat();

        cvtColor(image, gray, COLOR_BGR2GRAY);

        RectVector faces = detectFaces(gray);

        if (faces.size() == 0) {

            System.out.println("No face detected");

            faces.close();
            gray.close();
            image.close();

            return null;
        }

        if (faces.size() > 1) {

            System.out.println(
                    "Multiple faces detected. " +
                    "Only one person is allowed.");

            faces.close();
            gray.close();
            image.close();

            return null;
        }

        Mat face = new Mat(
                gray,
                faces.get(0)).clone();

        resize(
                face,
                face,
                new Size(FACE_WIDTH, FACE_HEIGHT));

        faces.close();
        gray.close();
        image.close();

        return face;
    }

    // ==========================================
    // NORMALIZE FACE
    // ==========================================

    private void normalizeFace(Mat face) {

        resize(
                face,
                face,
                new Size(FACE_WIDTH, FACE_HEIGHT));

        equalizeHist(face, face);
    }

    // ==========================================
    // CHECK FACE DURING REGISTRATION
    // ==========================================

    public boolean isFacePresent(byte[] imageBytes) {

        try {

            Mat face = extractFace(imageBytes);

            if (face == null) {
                return false;
            }

            boolean valid = !face.empty();

            face.close();

            return valid;

        } catch (Exception e) {

            e.printStackTrace();

            return false;
        }
    }

    // ==========================================
    // REGISTER USER FACE
    // ==========================================

    public synchronized void trainUser(
            Long userId,
            byte[] imageBytes) throws Exception {

        if (userId == null) {

            throw new Exception("Invalid user ID");
        }

        Mat face = extractFace(imageBytes);

        if (face == null || face.empty()) {

            throw new Exception(
                    "Please capture one clear face");
        }

        Path userFolder = Paths.get(
                DATA_FOLDER,
                String.valueOf(userId));

        Files.createDirectories(userFolder);

        String faceFile = userFolder
                .resolve("face.png")
                .toString();

        boolean saved = imwrite(faceFile, face);

        face.close();

        if (!saved) {

            throw new Exception(
                    "Unable to save face image");
        }

        System.out.println(
                "Face saved: " + faceFile);

        trainModel();
    }

    // ==========================================
    // TRAIN ALL REGISTERED USERS
    // ==========================================

    private synchronized void trainModel()
            throws Exception {

        File folder = new File(DATA_FOLDER);

        File[] userFolders =
                folder.listFiles(File::isDirectory);

        if (userFolders == null ||
                userFolders.length == 0) {

            System.out.println(
                    "No registered face images");

            return;
        }

        List<Mat> faceImages = new ArrayList<>();

        List<Integer> userIds = new ArrayList<>();

        for (File userFolder : userFolders) {

            File faceFile = new File(
                    userFolder, "face.png");

            if (!faceFile.exists()) {
                continue;
            }

            int userId;

            try {

                userId = Integer.parseInt(
                        userFolder.getName());

            } catch (NumberFormatException e) {

                continue;
            }

            Mat face = imread(
                    faceFile.getAbsolutePath(),
                    IMREAD_GRAYSCALE);

            if (face.empty()) {

                face.close();

                continue;
            }

            normalizeFace(face);

            faceImages.add(face);

            userIds.add(userId);

            System.out.println(
                    "Training user ID: " + userId);
        }

        if (faceImages.isEmpty()) {

            System.out.println(
                    "No valid training images");

            return;
        }

        MatVector images =
                new MatVector(faceImages.size());

        Mat labels = new Mat(
                faceImages.size(),
                1,
                CV_32SC1);

        IntBuffer buffer = labels.createBuffer();

        for (int i = 0; i < faceImages.size(); i++) {

            images.put(i, faceImages.get(i));

            buffer.put(i, userIds.get(i));
        }

        LBPHFaceRecognizer recognizer =
                LBPHFaceRecognizer.create(
                        1,
                        8,
                        8,
                        8,
                        FACE_THRESHOLD);

        recognizer.train(images, labels);

        recognizer.write(MODEL_FILE);

        System.out.println(
                "==========================");

        System.out.println(
                "FACE MODEL TRAINED SUCCESSFULLY");

        System.out.println(
                "Total training images: " +
                faceImages.size());

        System.out.println(
                "Model saved: " + MODEL_FILE);

        System.out.println(
                "==========================");

        recognizer.close();
        images.close();
        labels.close();

        for (Mat face : faceImages) {
            face.close();
        }
    }

    // ==========================================
    // FACE AUTHENTICATION
    // ==========================================

    public synchronized boolean authenticate(
            byte[] imageBytes,
            Long userId) throws Exception {

        if (userId == null) {
            return false;
        }

        // CHECK REGISTERED USER FACE

        File faceFile = new File(
                DATA_FOLDER + File.separator +
                userId + File.separator + "face.png");

        if (!faceFile.exists()) {

            System.out.println(
                    "Registered face not found: " +
                    faceFile.getAbsolutePath());

            return false;
        }

        // CAPTURE CURRENT FACE

        Mat capturedFace = extractFace(imageBytes);

        if (capturedFace == null ||
                capturedFace.empty()) {

            return false;
        }

        // LOAD REGISTERED FACE

        Mat registeredFace = imread(
                faceFile.getAbsolutePath(),
                IMREAD_GRAYSCALE);

        if (registeredFace.empty()) {

            capturedFace.close();
            registeredFace.close();

            return false;
        }

        normalizeFace(capturedFace);
        normalizeFace(registeredFace);

        // TRAIN USING EXPECTED USER FACE

        MatVector images = new MatVector(1);

        images.put(0, registeredFace);

        Mat labels = new Mat(1, 1, CV_32SC1);

        IntBuffer buffer = labels.createBuffer();

        buffer.put(0, userId.intValue());

        LBPHFaceRecognizer recognizer =
                LBPHFaceRecognizer.create(
                        1,
                        8,
                        8,
                        8,
                        FACE_THRESHOLD);

        recognizer.train(images, labels);

        // PREDICT FACE

        int[] predictedLabel = new int[1];

        double[] confidence = new double[1];

        recognizer.predict(
                capturedFace,
                predictedLabel,
                confidence);

        System.out.println(
                "==========================");

        System.out.println(
                "Expected User ID: " + userId);

        System.out.println(
                "Predicted User ID: " +
                predictedLabel[0]);

        System.out.println(
                "Confidence: " + confidence[0]);

        System.out.println(
                "Threshold: " + FACE_THRESHOLD);

        boolean matched =
                predictedLabel[0] == userId.intValue()
                && Double.isFinite(confidence[0])
                && confidence[0] >= 0
                && confidence[0] < FACE_THRESHOLD;

        if (matched) {

            System.out.println(
                    "FACE AUTHENTICATION SUCCESS");

        } else {

            System.out.println(
                    "FACE AUTHENTICATION FAILED");
        }

        System.out.println(
                "==========================");

        recognizer.close();
        images.close();
        labels.close();
        capturedFace.close();
        registeredFace.close();

        return matched;
    }
}
