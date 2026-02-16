package x404.kouldyeri.controller;

import javafx.animation.*;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import x404.kouldyeri.util.DBConnection;

import java.io.File;
import java.io.InputStream;
import java.sql.*;
import java.time.LocalDate;
import java.util.regex.Pattern;

public class InscriptionController {

    @FXML private TextField nomField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private DatePicker dateNaissancePicker;
    @FXML private ComboBox<String> regionComboBox;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private Label messageLabel;
    @FXML private ImageView photoImageView;

    private String photoPath;

    // Patterns de validation
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern NOM_PATTERN =
            Pattern.compile("^[a-zA-ZÀ-ÿ\\s'-]{2,50}$");

    @FXML
    public void initialize() {
        regionComboBox.getItems().addAll(
                "Ariana", "Béja", "Ben Arous", "Bizerte", "Gabès", "Gafsa",
                "Jendouba", "Kairouan", "Kasserine", "Kebili", "Kef", "Mahdia",
                "Manouba", "Medenine", "Monastir", "Nabeul", "Sfax",
                "Sidi Bouzid", "Siliana", "Sousse", "Tataouine",
                "Tozeur", "Tunis", "Zaghouan"
        );

        roleComboBox.getItems().addAll("user", "femmeVendeuse");
        roleComboBox.setValue("user");

        setupValidationListeners();
    }

    /**
     * Charge le logo avec plusieurs chemins possibles
     */
    private Image loadLogo() {
        String[] possiblePaths = {
                "/x404/kouldyeri/images/logo.png",
                "/images/logo.png",
                "/logo.png"
        };

        for (String path : possiblePaths) {
            try {
                InputStream logoStream = getClass().getResourceAsStream(path);
                if (logoStream != null) {
                    System.out.println("✅ Logo trouvé dans : " + path);
                    return new Image(logoStream);
                }
            } catch (Exception e) {
                System.err.println("Tentative échouée pour : " + path);
            }
        }

        String[] filePaths = {
                "src/main/resources/x404/kouldyeri/images/logo.png",
                "src/main/resources/images/logo.png"
        };

        for (String path : filePaths) {
            try {
                File logoFile = new File(path);
                if (logoFile.exists()) {
                    System.out.println("✅ Logo trouvé dans : " + logoFile.getAbsolutePath());
                    return new Image(logoFile.toURI().toString());
                }
            } catch (Exception e) {
                System.err.println("Tentative échouée pour : " + path);
            }
        }

        System.err.println("❌ Logo non trouvé dans aucun des chemins");
        return null;
    }

    /**
     * Crée une icône avec le logo
     */
    private ImageView createLogoIcon() {
        try {
            Image logoImage = loadLogo();
            if (logoImage != null) {
                ImageView icon = new ImageView(logoImage);
                icon.setFitWidth(20);
                icon.setFitHeight(20);
                icon.setPreserveRatio(true);
                return icon;
            }
        } catch (Exception e) {
            System.err.println("Impossible de charger l'icône: " + e.getMessage());
        }
        return null;
    }

    /**
     * Configure les listeners pour la validation en temps réel
     */
    private void setupValidationListeners() {
        // Validation du nom
        nomField.textProperty().addListener((obs, old, newVal) -> {
            messageLabel.setGraphic(null);
            messageLabel.setText("");

            if (!newVal.isEmpty() && !NOM_PATTERN.matcher(newVal).matches()) {
                nomField.setStyle("-fx-border-color: red; -fx-border-width: 2;");
            } else {
                nomField.setStyle("-fx-border-color: #d6c6a5; -fx-border-width: 1.2;");
            }
        });

        // Validation de l'email
        emailField.textProperty().addListener((obs, old, newVal) -> {
            messageLabel.setGraphic(null);
            messageLabel.setText("");

            if (!newVal.isEmpty() && !EMAIL_PATTERN.matcher(newVal).matches()) {
                emailField.setStyle("-fx-border-color: red; -fx-border-width: 2;");
            } else {
                emailField.setStyle("-fx-border-color: #d6c6a5; -fx-border-width: 1.2;");
            }
        });

        // Validation du mot de passe
        passwordField.textProperty().addListener((obs, old, newVal) -> {
            messageLabel.setGraphic(null);
            messageLabel.setText("");

            if (!newVal.isEmpty() && newVal.length() < 6) {
                passwordField.setStyle("-fx-border-color: red; -fx-border-width: 2;");
            } else {
                passwordField.setStyle("-fx-border-color: #d6c6a5; -fx-border-width: 1.2;");
            }
        });
    }

    @FXML
    private void choisirPhoto() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir une photo de profil");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        File file = chooser.showOpenDialog(nomField.getScene().getWindow());
        if (file != null) {
            // Vérifier la taille du fichier (max 5 MB)
            long fileSizeInMB = file.length() / (1024 * 1024);
            if (fileSizeInMB > 5) {
                showAlertWithLogo(Alert.AlertType.WARNING, "Attention",
                        "La taille de l'image ne doit pas dépasser 5 MB.\nTaille actuelle: " + fileSizeInMB + " MB");
                return;
            }

            photoPath = file.getAbsolutePath();
            photoImageView.setImage(new Image(file.toURI().toString()));
        }
    }

    /**
     * Affiche un splash screen de succès professionnel avec animation de 4 secondes
     */
    private void showSuccessSplash(String nom, Runnable onComplete) {
        Stage splashStage = new Stage();
        splashStage.initStyle(StageStyle.TRANSPARENT);
        splashStage.initModality(javafx.stage.Modality.APPLICATION_MODAL);

        VBox splashContainer = new VBox(30);
        splashContainer.setAlignment(Pos.CENTER);
        splashContainer.setPadding(new Insets(60, 100, 60, 100));
        splashContainer.setStyle(
                "-fx-background-color: linear-gradient(135deg, #51cf66 0%, #37b24d 50%, #2f9e44 100%);" +
                        "-fx-background-radius: 35;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.6), 40, 0, 0, 15);"
        );

        // Logo avec animations
        try {
            Image logoImage = loadLogo();
            if (logoImage != null) {
                ImageView logoView = new ImageView(logoImage);
                logoView.setFitWidth(150);
                logoView.setFitHeight(150);
                logoView.setPreserveRatio(true);

                // Animation de scale (zoom in)
                ScaleTransition scaleTransition = new ScaleTransition(Duration.seconds(0.8), logoView);
                scaleTransition.setFromX(0.0);
                scaleTransition.setFromY(0.0);
                scaleTransition.setToX(1.0);
                scaleTransition.setToY(1.0);
                scaleTransition.setInterpolator(Interpolator.EASE_OUT);

                // Animation de rotation
                RotateTransition rotateTransition = new RotateTransition(Duration.seconds(1.2), logoView);
                rotateTransition.setFromAngle(0);
                rotateTransition.setToAngle(360);
                rotateTransition.setInterpolator(Interpolator.EASE_BOTH);

                ParallelTransition parallelTransition = new ParallelTransition(scaleTransition, rotateTransition);
                parallelTransition.play();

                splashContainer.getChildren().add(logoView);
            } else {
                // Si le logo n'est pas trouvé, afficher une icône de succès
                Label logoText = new Label("✓");
                logoText.setStyle("-fx-font-size: 120px; -fx-text-fill: white; -fx-font-weight: bold;");
                splashContainer.getChildren().add(logoText);
            }
        } catch (Exception e) {
            System.err.println("Impossible de charger le logo: " + e.getMessage());
        }

        // Texte "Félicitations!"
        Label congratsLabel = new Label("Félicitations !");
        congratsLabel.setStyle(
                "-fx-font-size: 38px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.7), 20, 0, 0, 8);"
        );
        congratsLabel.setOpacity(0);

        FadeTransition fadeInCongrats = new FadeTransition(Duration.seconds(0.8), congratsLabel);
        fadeInCongrats.setFromValue(0.0);
        fadeInCongrats.setToValue(1.0);
        fadeInCongrats.setDelay(Duration.seconds(0.6));

        splashContainer.getChildren().add(congratsLabel);

        // Nom de l'utilisateur
        Label userNameLabel = new Label(nom);
        userNameLabel.setStyle(
                "-fx-font-size: 30px;" +
                        "-fx-font-weight: 600;" +
                        "-fx-text-fill: #FFD700;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.6), 15, 0, 0, 6);"
        );
        userNameLabel.setOpacity(0);

        FadeTransition fadeInName = new FadeTransition(Duration.seconds(0.8), userNameLabel);
        fadeInName.setFromValue(0.0);
        fadeInName.setToValue(1.0);
        fadeInName.setDelay(Duration.seconds(1.2));

        TranslateTransition translateName = new TranslateTransition(Duration.seconds(0.8), userNameLabel);
        translateName.setFromY(30);
        translateName.setToY(0);
        translateName.setDelay(Duration.seconds(1.2));

        ParallelTransition nameAnimation = new ParallelTransition(fadeInName, translateName);

        splashContainer.getChildren().add(userNameLabel);

        // Message de succès avec points bonus
        Label successLabel = new Label("Votre compte est prêt !");
        successLabel.setStyle(
                "-fx-font-size: 22px;" +
                        "-fx-font-weight: normal;" +
                        "-fx-text-fill: white;"
        );
        successLabel.setOpacity(0);

        FadeTransition fadeInSuccess = new FadeTransition(Duration.seconds(0.8), successLabel);
        fadeInSuccess.setFromValue(0.0);
        fadeInSuccess.setToValue(1.0);
        fadeInSuccess.setDelay(Duration.seconds(1.8));

        splashContainer.getChildren().add(successLabel);

        // ⭐ NOUVEAU: Message des 50 points bonus
        Label bonusLabel = new Label("🏆 + 50 Points de Bienvenue !");
        bonusLabel.setStyle(
                "-fx-font-size: 20px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #FFD700;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.7), 15, 0, 0, 5);"
        );
        bonusLabel.setOpacity(0);

        FadeTransition fadeInBonus = new FadeTransition(Duration.seconds(0.8), bonusLabel);
        fadeInBonus.setFromValue(0.0);
        fadeInBonus.setToValue(1.0);
        fadeInBonus.setDelay(Duration.seconds(2.2));

        ScaleTransition scaleBonus = new ScaleTransition(Duration.seconds(0.5), bonusLabel);
        scaleBonus.setFromX(0.5);
        scaleBonus.setFromY(0.5);
        scaleBonus.setToX(1.0);
        scaleBonus.setToY(1.0);
        scaleBonus.setDelay(Duration.seconds(2.2));

        ParallelTransition bonusAnimation = new ParallelTransition(fadeInBonus, scaleBonus);

        splashContainer.getChildren().add(bonusLabel);

        // Sous-titre
        Label subtitleLabel = new Label("Redirection vers la page de connexion...");
        subtitleLabel.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-font-weight: normal;" +
                        "-fx-text-fill: rgba(255, 255, 255, 0.9);"
        );
        subtitleLabel.setOpacity(0);

        FadeTransition fadeInSubtitle = new FadeTransition(Duration.seconds(0.6), subtitleLabel);
        fadeInSubtitle.setFromValue(0.0);
        fadeInSubtitle.setToValue(1.0);
        fadeInSubtitle.setDelay(Duration.seconds(2.8));

        splashContainer.getChildren().add(subtitleLabel);

        // Barre de progression
        ProgressBar progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(300);
        progressBar.setStyle(
                "-fx-accent: #FFD700;" +
                        "-fx-background-color: rgba(255, 255, 255, 0.3);" +
                        "-fx-background-radius: 10;"
        );
        progressBar.setOpacity(0);

        FadeTransition fadeInProgress = new FadeTransition(Duration.seconds(0.4), progressBar);
        fadeInProgress.setFromValue(0.0);
        fadeInProgress.setToValue(1.0);
        fadeInProgress.setDelay(Duration.seconds(3.2));

        splashContainer.getChildren().add(progressBar);

        // Animation de la barre de progression
        Timeline progressTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(progressBar.progressProperty(), 0)),
                new KeyFrame(Duration.seconds(4), new KeyValue(progressBar.progressProperty(), 1))
        );

        // Créer la scène
        Scene splashScene = new Scene(splashContainer);
        splashScene.setFill(javafx.scene.paint.Color.TRANSPARENT);
        splashStage.setScene(splashScene);

        splashStage.centerOnScreen();

        // Démarrer toutes les animations
        fadeInCongrats.play();
        nameAnimation.play();
        fadeInSuccess.play();
        bonusAnimation.play(); // ⭐ Animation des points bonus
        fadeInSubtitle.play();
        fadeInProgress.play();
        progressTimeline.play();

        // Fermer après 4 secondes
        Timeline closeTimeline = new Timeline(new KeyFrame(Duration.seconds(4), event -> {
            FadeTransition fadeOut = new FadeTransition(Duration.seconds(0.5), splashContainer);
            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.0);
            fadeOut.setOnFinished(e -> {
                splashStage.close();
                if (onComplete != null) {
                    onComplete.run();
                }
            });
            fadeOut.play();
        }));
        closeTimeline.play();

        splashStage.show();
    }

    @FXML
    private void handleInscription() {
        String nom = nomField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        LocalDate dateNaissance = dateNaissancePicker.getValue();
        String region = regionComboBox.getValue();
        String role = roleComboBox.getValue();

        // Validation complète
        StringBuilder errors = new StringBuilder();

        // 1. Vérifier les champs vides
        if (nom.isEmpty()) {
            errors.append("• Le nom est obligatoire\n");
        }
        if (email.isEmpty()) {
            errors.append("• L'email est obligatoire\n");
        }
        if (password.isEmpty()) {
            errors.append("• Le mot de passe est obligatoire\n");
        }
        if (dateNaissance == null) {
            errors.append("• La date de naissance est obligatoire\n");
        }
        if (region == null || region.isEmpty()) {
            errors.append("• Veuillez sélectionner une région\n");
        }
        if (role == null || role.isEmpty()) {
            errors.append("• Veuillez sélectionner un rôle\n");
        }

        // 2. Valider le nom
        if (!nom.isEmpty() && !NOM_PATTERN.matcher(nom).matches()) {
            errors.append("• Le nom doit contenir entre 2 et 50 lettres uniquement\n");
        }

        // 3. Valider l'email
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            errors.append("• Format d'email invalide (ex: nom@domaine.com)\n");
        }

        // 4. Valider le mot de passe
        if (!password.isEmpty() && password.length() < 6) {
            errors.append("• Le mot de passe doit contenir au moins 6 caractères\n");
        }
        if (password.length() > 50) {
            errors.append("• Le mot de passe ne doit pas dépasser 50 caractères\n");
        }

        // 5. Valider la date de naissance
        if (dateNaissance != null) {
            if (dateNaissance.isAfter(LocalDate.now())) {
                errors.append("• La date de naissance ne peut pas être dans le futur\n");
            } else if (!validerAge(dateNaissance)) {
                errors.append("• Vous devez avoir au moins 13 ans pour vous inscrire\n");
            } else if (dateNaissance.isBefore(LocalDate.now().minusYears(120))) {
                errors.append("• Date de naissance invalide\n");
            }
        }

        // Si des erreurs existent, afficher et annuler
        if (errors.length() > 0) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Erreurs de validation",
                    "Veuillez corriger les erreurs suivantes :\n\n" + errors.toString());
            afficherErreur("Veuillez corriger les erreurs de saisie");
            return;
        }

        // 6. Vérifier si l'email existe déjà
        if (emailExiste(email)) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Email déjà utilisé",
                    "Cet email est déjà associé à un compte.\n\nVeuillez utiliser un autre email.");
            afficherErreur("Cet email est déjà utilisé");
            emailField.requestFocus();
            return;
        }

        // ⭐ POINTS D'INSCRIPTION BONUS
        int pointsInscription = 50;

        // Insertion en base de données
        try (Connection conn = DBConnection.getConnection()) {
            // 1️⃣ Insérer l'utilisateur
            String sql = """
                INSERT INTO utilisateur
                (nom, email, motDePasse, dateNaissance, region, role, photo)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

            PreparedStatement pst = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            pst.setString(1, nom);
            pst.setString(2, email);
            pst.setString(3, password);
            pst.setDate(4, java.sql.Date.valueOf(dateNaissance));
            pst.setString(5, region);
            pst.setString(6, role.equals("femmeVendeuse") ? "admin" : "user");
            pst.setString(7, photoPath);

            int rowsAffected = pst.executeUpdate();

            if (rowsAffected > 0) {
                // 2️⃣ Récupérer l'ID du nouvel utilisateur
                ResultSet generatedKeys = pst.getGeneratedKeys();
                if (generatedKeys.next()) {
                    int newUserId = generatedKeys.getInt(1);

                    // 3️⃣ ⭐ AJOUTER LES 50 POINTS D'INSCRIPTION
                    String insertPoints = "INSERT INTO PointsSolde (idUtilisateur, solde) VALUES (?, ?)";
                    try (PreparedStatement pstPoints = conn.prepareStatement(insertPoints)) {
                        pstPoints.setInt(1, newUserId);
                        pstPoints.setInt(2, pointsInscription);
                        pstPoints.executeUpdate();
                        System.out.println("✅ 50 points d'inscription ajoutés pour l'utilisateur ID: " + newUserId);
                    } catch (SQLException e) {
                        // Essayer avec minuscules si la première tentative échoue
                        insertPoints = "INSERT INTO pointssolde (idUtilisateur, solde) VALUES (?, ?)";
                        try (PreparedStatement pstPoints = conn.prepareStatement(insertPoints)) {
                            pstPoints.setInt(1, newUserId);
                            pstPoints.setInt(2, pointsInscription);
                            pstPoints.executeUpdate();
                            System.out.println("✅ 50 points d'inscription ajoutés pour l'utilisateur ID: " + newUserId);
                        }
                    }
                }

                afficherSucces("✓ Inscription réussie !");

                // 4️⃣ Afficher le splash screen de succès pendant 4 secondes
                showSuccessSplash(nom, this::retourLogin);
            }

        } catch (Exception e) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Erreur",
                    "Une erreur s'est produite lors de l'inscription :\n\n" + e.getMessage());
            afficherErreur("Erreur lors de l'inscription");
            e.printStackTrace();
        }
    }

    private boolean emailExiste(String email) {
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT COUNT(*) FROM utilisateur WHERE email = ?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, email);

            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean validerAge(LocalDate dateNaissance) {
        if (dateNaissance == null) return false;

        LocalDate aujourdhui = LocalDate.now();
        int age = aujourdhui.getYear() - dateNaissance.getYear();

        if (dateNaissance.plusYears(age).isAfter(aujourdhui)) {
            age--;
        }

        return age >= 13;
    }

    private void afficherErreur(String message) {
        messageLabel.setGraphic(createLogoIcon());
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #ff6b6b; -fx-font-weight: bold;");
        messageLabel.setGraphicTextGap(8);
    }

    private void afficherSucces(String message) {
        messageLabel.setGraphic(createLogoIcon());
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #51cf66; -fx-font-weight: bold;");
        messageLabel.setGraphicTextGap(8);
    }

    private void showAlertWithLogo(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);

        VBox mainContainer = new VBox(20);
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPadding(new Insets(30, 40, 30, 40));
        mainContainer.setStyle("-fx-background-color: white;");

        VBox headerBox = new VBox(15);
        headerBox.setAlignment(Pos.CENTER);

        try {
            Image logoImage = loadLogo();
            if (logoImage != null) {
                ImageView logoView = new ImageView(logoImage);
                logoView.setFitWidth(80);
                logoView.setFitHeight(80);
                logoView.setPreserveRatio(true);
                headerBox.getChildren().add(logoView);
            }
        } catch (Exception e) {
            System.err.println("Impossible de charger le logo: " + e.getMessage());
        }

        Label iconLabel = new Label();
        switch (type) {
            case ERROR:
                iconLabel.setText("❌");
                iconLabel.setStyle("-fx-font-size: 40px; -fx-text-fill: #e50914;");
                break;
            case WARNING:
                iconLabel.setText("⚠️");
                iconLabel.setStyle("-fx-font-size: 40px; -fx-text-fill: #ffa500;");
                break;
            case INFORMATION:
                iconLabel.setText("✓");
                iconLabel.setStyle("-fx-font-size: 50px; -fx-text-fill: #51cf66; -fx-font-weight: bold;");
                break;
        }

        headerBox.getChildren().add(iconLabel);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1a1a1a;");
        headerBox.getChildren().add(titleLabel);

        mainContainer.getChildren().add(headerBox);

        Region separator = new Region();
        separator.setPrefHeight(1);
        separator.setStyle("-fx-background-color: linear-gradient(to right, transparent, #e0e0e0, transparent);");
        mainContainer.getChildren().add(separator);

        Label messageLabel = new Label(message);
        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(450);
        messageLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #333333; -fx-line-spacing: 5px;");
        messageLabel.setAlignment(Pos.CENTER);
        mainContainer.getChildren().add(messageLabel);

        alert.getDialogPane().setContent(mainContainer);

        DialogPane alertPane = alert.getDialogPane();
        alertPane.setStyle("-fx-background-color: white; -fx-background-radius: 15;");

        alert.setOnShowing(e -> {
            for (ButtonType buttonType : alert.getButtonTypes()) {
                Button button = (Button) alertPane.lookupButton(buttonType);
                if (button != null) {
                    if (buttonType == ButtonType.OK || buttonType.getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                        button.setStyle(
                                "-fx-background-color: linear-gradient(to right, #e50914, #b20710); " +
                                        "-fx-text-fill: white; " +
                                        "-fx-font-weight: bold; " +
                                        "-fx-font-size: 14px; " +
                                        "-fx-padding: 12 35; " +
                                        "-fx-background-radius: 25; " +
                                        "-fx-cursor: hand; " +
                                        "-fx-effect: dropshadow(gaussian, rgba(229,9,20,0.3), 8, 0, 0, 2);"
                        );
                    } else {
                        button.setStyle(
                                "-fx-background-color: white; " +
                                        "-fx-text-fill: #1a1a1a; " +
                                        "-fx-font-weight: bold; " +
                                        "-fx-font-size: 14px; " +
                                        "-fx-padding: 12 35; " +
                                        "-fx-background-radius: 25; " +
                                        "-fx-border-color: #e50914; " +
                                        "-fx-border-width: 2; " +
                                        "-fx-border-radius: 25; " +
                                        "-fx-cursor: hand;"
                        );
                    }
                }
            }
        });

        alert.showAndWait();
    }

    @FXML
    private void retourLogin() {
        try {
            Parent root = FXMLLoader.load(
                    getClass().getResource("/x404/kouldyeri/view/LoginView.fxml"));
            Stage stage = (Stage) nomField.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("KoulDyeri - Connexion");
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}