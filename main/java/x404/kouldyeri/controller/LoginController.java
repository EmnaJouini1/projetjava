package x404.kouldyeri.controller;

import javafx.animation.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import x404.kouldyeri.model.Utilisateur;
import x404.kouldyeri.util.DBConnection;

import java.io.*;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.*;

public class LoginController implements Initializable {

    @FXML
    private ComboBox<String> emailComboBox;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label messageLabel;

    @FXML
    private CheckBox rememberMeCheckbox;

    private static final String CREDENTIALS_FILE = "saved_accounts.dat";
    private Map<String, String> savedAccounts = new HashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        loadSavedAccounts();
        populateEmailComboBox();

        // ========== CORRECTION : Éviter la boucle infinie avec un flag ==========
        final boolean[] isUpdating = {false};

        emailComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && savedAccounts.containsKey(newValue)) {
                passwordField.setText(savedAccounts.get(newValue));
                rememberMeCheckbox.setSelected(true);
            }
        });

        emailComboBox.getEditor().textProperty().addListener((observable, oldValue, newValue) -> {
            // Effacer les messages d'erreur
            messageLabel.setGraphic(null);
            messageLabel.setText("");

            // Filtrer la liste SANS créer de boucle infinie
            if (!isUpdating[0] && newValue != null && !newValue.isEmpty()) {
                isUpdating[0] = true;
                try {
                    filterEmailList(newValue);
                } finally {
                    isUpdating[0] = false;
                }
            }
        });

        passwordField.textProperty().addListener((observable, oldValue, newValue) -> {
            messageLabel.setGraphic(null);
            messageLabel.setText("");
        });

        passwordField.setOnAction(event -> handleLogin());
        emailComboBox.getEditor().setOnAction(event -> passwordField.requestFocus());
    }

    private void loadSavedAccounts() {
        File file = new File(CREDENTIALS_FILE);
        if (file.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                savedAccounts = (Map<String, String>) ois.readObject();
                System.out.println("✅ Comptes chargés: " + savedAccounts.size());
            } catch (Exception e) {
                System.err.println("❌ Erreur lors du chargement des comptes: " + e.getMessage());
                savedAccounts = new HashMap<>();
            }
        }
    }

    private void saveAccounts() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(CREDENTIALS_FILE))) {
            oos.writeObject(savedAccounts);
            System.out.println("✅ Comptes sauvegardés: " + savedAccounts.size());
        } catch (Exception e) {
            System.err.println("❌ Erreur lors de la sauvegarde des comptes: " + e.getMessage());
        }
    }

    private void populateEmailComboBox() {
        ObservableList<String> emails = FXCollections.observableArrayList(savedAccounts.keySet());
        emailComboBox.setItems(emails);
    }

    private void filterEmailList(String searchText) {
        if (searchText == null || searchText.trim().isEmpty()) {
            populateEmailComboBox();
            return;
        }

        ObservableList<String> filteredList = FXCollections.observableArrayList();

        for (String email : savedAccounts.keySet()) {
            if (email.toLowerCase().contains(searchText.toLowerCase())) {
                filteredList.add(email);
            }
        }

        emailComboBox.setItems(filteredList);

        if (!filteredList.isEmpty()) {
            emailComboBox.show();
        }
    }

    private void addAccount(String email, String password) {
        savedAccounts.put(email, password);
        saveAccounts();
        populateEmailComboBox();
    }

    private void removeAccount(String email) {
        savedAccounts.remove(email);
        saveAccounts();
        populateEmailComboBox();
    }

    private boolean isValidEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        return email.matches(emailRegex);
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

        // Essayer avec InputStream (ressources)
        for (String path : possiblePaths) {
            try {
                InputStream logoStream = getClass().getResourceAsStream(path);
                if (logoStream != null) {
                    System.out.println("✅ Logo trouvé dans : " + path);
                    return new Image(logoStream);
                }
            } catch (Exception e) {
                // Continue silencieusement
            }
        }

        // Essayer avec File (chemin absolu)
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
                // Continue silencieusement
            }
        }

        System.err.println("❌ Logo non trouvé dans aucun des chemins");
        return null;
    }

    private ImageView createErrorIcon() {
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

    private void showInlineError(String message) {
        messageLabel.setGraphic(createErrorIcon());
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #ffb4a2; -fx-font-size: 12px;");
        messageLabel.setGraphicTextGap(8);
    }

    private void showInlineSuccess(String message) {
        messageLabel.setGraphic(createErrorIcon());
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #51cf66; -fx-font-size: 12px;");
        messageLabel.setGraphicTextGap(8);
    }

    /**
     * Affiche un splash screen de bienvenue professionnel avec animation de 4 secondes
     */
    private void showWelcomeSplash(Utilisateur utilisateur, Runnable onComplete) {
        Stage splashStage = new Stage();
        splashStage.initStyle(StageStyle.TRANSPARENT);
        splashStage.initModality(javafx.stage.Modality.APPLICATION_MODAL);

        VBox splashContainer = new VBox(30);
        splashContainer.setAlignment(Pos.CENTER);
        splashContainer.setPadding(new Insets(60, 100, 60, 100));
        splashContainer.setStyle(
                "-fx-background-color: linear-gradient(135deg, #667eea 0%, #764ba2 25%, #f093fb 50%, #4facfe 75%, #00f2fe 100%);" +
                        "-fx-background-radius: 35;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.6), 40, 0, 0, 15);"
        );

        // Logo avec animations
        try {
            Image logoImage = loadLogo();
            if (logoImage != null) {
                ImageView logoView = new ImageView(logoImage);
                logoView.setFitWidth(180);
                logoView.setFitHeight(180);
                logoView.setPreserveRatio(true);

                // Animation de scale (zoom in)
                ScaleTransition scaleTransition = new ScaleTransition(Duration.seconds(1), logoView);
                scaleTransition.setFromX(0.0);
                scaleTransition.setFromY(0.0);
                scaleTransition.setToX(1.0);
                scaleTransition.setToY(1.0);
                scaleTransition.setInterpolator(Interpolator.EASE_OUT);

                // Animation de rotation
                RotateTransition rotateTransition = new RotateTransition(Duration.seconds(1.5), logoView);
                rotateTransition.setFromAngle(0);
                rotateTransition.setToAngle(360);
                rotateTransition.setInterpolator(Interpolator.EASE_BOTH);

                // Démarrer les animations en parallèle
                ParallelTransition parallelTransition = new ParallelTransition(scaleTransition, rotateTransition);
                parallelTransition.play();

                splashContainer.getChildren().add(logoView);
            } else {
                // Si le logo n'est pas trouvé, afficher un texte alternatif
                Label logoText = new Label("🌶️");
                logoText.setStyle("-fx-font-size: 120px;");
                splashContainer.getChildren().add(logoText);
            }
        } catch (Exception e) {
            System.err.println("Impossible de charger le logo: " + e.getMessage());
        }

        // Texte "Bienvenue fi Koujintek"
        Label welcomeLabel = new Label("Bienvenue fi Koujintek");
        welcomeLabel.setStyle(
                "-fx-font-size: 42px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.7), 20, 0, 0, 8);"
        );
        welcomeLabel.setOpacity(0);

        // Animation de fade in pour le texte
        FadeTransition fadeInText = new FadeTransition(Duration.seconds(1), welcomeLabel);
        fadeInText.setFromValue(0.0);
        fadeInText.setToValue(1.0);
        fadeInText.setDelay(Duration.seconds(0.8));

        splashContainer.getChildren().add(welcomeLabel);

        // Nom de l'utilisateur avec style élégant
        Label userNameLabel = new Label(utilisateur.getNom());
        userNameLabel.setStyle(
                "-fx-font-size: 32px;" +
                        "-fx-font-weight: 600;" +
                        "-fx-text-fill: #FFD700;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.6), 15, 0, 0, 6);"
        );
        userNameLabel.setOpacity(0);

        // Animation de fade in + translation pour le nom
        FadeTransition fadeInName = new FadeTransition(Duration.seconds(1), userNameLabel);
        fadeInName.setFromValue(0.0);
        fadeInName.setToValue(1.0);
        fadeInName.setDelay(Duration.seconds(1.5));

        TranslateTransition translateName = new TranslateTransition(Duration.seconds(1), userNameLabel);
        translateName.setFromY(30);
        translateName.setToY(0);
        translateName.setDelay(Duration.seconds(1.5));

        ParallelTransition nameAnimation = new ParallelTransition(fadeInName, translateName);

        splashContainer.getChildren().add(userNameLabel);

        // Sous-titre
        Label subtitleLabel = new Label("Prêt(e) à démarrer votre expérience");
        subtitleLabel.setStyle(
                "-fx-font-size: 16px;" +
                        "-fx-font-weight: normal;" +
                        "-fx-text-fill: rgba(255, 255, 255, 0.9);"
        );
        subtitleLabel.setOpacity(0);

        FadeTransition fadeInSubtitle = new FadeTransition(Duration.seconds(0.8), subtitleLabel);
        fadeInSubtitle.setFromValue(0.0);
        fadeInSubtitle.setToValue(1.0);
        fadeInSubtitle.setDelay(Duration.seconds(2.2));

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

        FadeTransition fadeInProgress = new FadeTransition(Duration.seconds(0.5), progressBar);
        fadeInProgress.setFromValue(0.0);
        fadeInProgress.setToValue(1.0);
        fadeInProgress.setDelay(Duration.seconds(2.5));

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

        // Centrer le splash screen
        splashStage.centerOnScreen();

        // Démarrer toutes les animations
        fadeInText.play();
        nameAnimation.play();
        fadeInSubtitle.play();
        fadeInProgress.play();
        progressTimeline.play();

        // Fermer après 4 secondes et exécuter le callback
        Timeline closeTimeline = new Timeline(new KeyFrame(Duration.seconds(4), event -> {
            // Animation de fade out avant la fermeture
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
    public void handleLogin() {
        String email = emailComboBox.getEditor().getText().trim();
        String motDePasse = passwordField.getText();

        messageLabel.setGraphic(null);
        messageLabel.setText("");

        StringBuilder errors = new StringBuilder();

        if (email.isEmpty()) {
            errors.append("• L'email est obligatoire\n");
        } else if (!isValidEmail(email)) {
            errors.append("• Format d'email invalide (ex: nom@exemple.com)\n");
        } else if (email.length() > 100) {
            errors.append("• L'email ne doit pas dépasser 100 caractères\n");
        }

        if (motDePasse.isEmpty()) {
            errors.append("• Le mot de passe est obligatoire\n");
        } else if (motDePasse.length() < 6) {
            errors.append("• Le mot de passe doit contenir au moins 6 caractères\n");
        } else if (motDePasse.length() > 50) {
            errors.append("• Le mot de passe ne doit pas dépasser 50 caractères\n");
        }

        if (errors.length() > 0) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Erreurs de validation",
                    "Veuillez corriger les erreurs suivantes :\n\n" + errors.toString());
            showInlineError("Veuillez corriger les erreurs de saisie");
            return;
        }

        try {
            Connection conn = DBConnection.getConnection();

            if (conn == null) {
                showAlertWithLogo(Alert.AlertType.ERROR, "Erreur de connexion",
                        "Impossible de se connecter à la base de données.\nVeuillez vérifier votre configuration.");
                showInlineError("Erreur de connexion à la base de données");
                return;
            }

            String query = "SELECT * FROM utilisateur WHERE email = ? AND motDePasse = ?";
            PreparedStatement pst = conn.prepareStatement(query);
            pst.setString(1, email);
            pst.setString(2, motDePasse);

            ResultSet rs = pst.executeQuery();

            if (rs.next()) {
                showInlineSuccess("✓ Connexion réussie !");

                if (rememberMeCheckbox.isSelected()) {
                    addAccount(email, motDePasse);
                } else {
                    if (savedAccounts.containsKey(email)) {
                        removeAccount(email);
                    }
                }

                java.sql.Date sqlDate = rs.getDate("dateNaissance");
                LocalDate dateNaissance = (sqlDate != null) ? sqlDate.toLocalDate() : null;

                Utilisateur utilisateur = new Utilisateur(
                        rs.getInt("idUtilisateur"),
                        rs.getString("nom"),
                        rs.getString("email"),
                        rs.getString("motDePasse"),
                        dateNaissance,
                        rs.getString("region"),
                        rs.getString("role"),
                        rs.getString("photo")
                );

                rs.close();
                pst.close();
                conn.close();

                // Afficher le splash screen de bienvenue pendant 4 secondes
                String role = utilisateur.getRole();
                showWelcomeSplash(utilisateur, () -> {
                    // Après 4 secondes, rediriger selon le rôle
                    if ("admin".equalsIgnoreCase(role)) {
                        openUtilisateurView(utilisateur);
                    } else {
                        openClientView(utilisateur);
                    }
                });

            } else {
                showAlertWithLogo(Alert.AlertType.ERROR, "Échec de connexion",
                        "Email ou mot de passe incorrect.\n\nVeuillez vérifier vos identifiants et réessayer.");
                showInlineError("Email ou mot de passe incorrect");
            }

        } catch (Exception e) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Erreur",
                    "Une erreur s'est produite lors de la connexion :\n\n" + e.getMessage());
            showInlineError("Erreur lors de la connexion");
            e.printStackTrace();
        }
    }

    private void openUtilisateurView(Utilisateur utilisateur) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/x404/kouldyeri/view/UtilisateurView.fxml")
            );
            Parent root = loader.load();

            UtilisateurController.setUtilisateurConnecte(utilisateur);

            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("KoulDyeri - Gestion des Utilisateurs");
            stage.setMaximized(true);

        } catch (Exception e) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Erreur",
                    "Erreur lors de l'ouverture de la vue administrateur :\n\n" + e.getMessage());
            showInlineError("Erreur lors de l'ouverture de la vue");
            e.printStackTrace();
        }
    }

    private void openClientView(Utilisateur utilisateur) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/x404/kouldyeri/view/ClientView.fxml")
            );
            Parent root = loader.load();

            ClientController.setUtilisateurConnecte(utilisateur);

            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("KoulDyeri - Espace Client");
            stage.setMaximized(true);

        } catch (Exception e) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Erreur",
                    "Erreur lors de l'ouverture de la vue client :\n\n" + e.getMessage());
            showInlineError("Erreur lors de l'ouverture de la vue");
            e.printStackTrace();
        }
    }

    @FXML
    public void openInscriptionView() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/x404/kouldyeri/view/InscriptionView.fxml")
            );
            Parent root = loader.load();

            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("KoulDyeri - Inscription");
            stage.centerOnScreen();

        } catch (Exception e) {
            showAlertWithLogo(Alert.AlertType.ERROR, "Erreur",
                    "Impossible d'ouvrir la page d'inscription :\n\n" + e.getMessage());
            showInlineError("Erreur lors de l'ouverture de l'inscription");
            e.printStackTrace();
        }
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
        iconLabel.setStyle("-fx-font-size: 40px;");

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
            case CONFIRMATION:
                iconLabel.setText("❓");
                iconLabel.setStyle("-fx-font-size: 40px; -fx-text-fill: #3b82f6;");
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
}