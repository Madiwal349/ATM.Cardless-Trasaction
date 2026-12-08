
package com.example.faceatm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.example.faceatm.service.FaceRecognitionService;

public class RestoreFace {

    public static void main(String[] args) {

        try {

            Path photo = Paths.get(
                    "face-data/original_face.jpg");

            Path registeredFace = Paths.get(
                    "face-data/1/face.png");

            if (Files.exists(registeredFace)) {

                System.out.println(
                        "Registered face already exists.");

                return;
            }

            if (!Files.exists(photo)) {

                System.out.println(
                        "Original photograph not found!");

                System.out.println(photo.toAbsolutePath());

                return;
            }

            byte[] image = Files.readAllBytes(photo);

            FaceRecognitionService service =
                    new FaceRecognitionService();

            if (!service.isFacePresent(image)) {

                System.out.println(
                        "Single face not detected!");

                return;
            }

            service.trainUser(1L, image);

            System.out.println("========================");
            System.out.println("FACE RESTORED SUCCESSFULLY");
            System.out.println("User ID: 1");
            System.out.println("========================");

        } catch (Exception e) {

            System.out.println("Face restoration failed!");

            e.printStackTrace();
        }
    }
}

