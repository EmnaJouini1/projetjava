package x404.kouldyeri.controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Circle;
import javafx.scene.image.Image;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import x404.kouldyeri.model.Utilisateur;
import x404.kouldyeri.util.DBConnection;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class ClientController implements Initializable {

    @FXML private Label lblProfileName;
    @FXML private Label lblProfileRole;
    @FXML private Label lblProfileInitials;
    @FXML private Label lblHeaderProfileInitials;
    @FXML private Label lblWelcomeMessage;
    @FXML private Circle sidebarProfileCircle;
    @FXML private Circle headerProfileCircle;
    @FXML private StackPane overlayPane;
    @FXML private VBox profilePopup;
    @FXML private Label lblPopupNom;
    @FXML private Label lblPopupEmail;
    @FXML private Label lblPopupDateNaissance;
    @FXML private Label lblPopupRegion;
    @FXML private Label lblPopupRole;
    @FXML private Label lblPopupInitials;
    @FXML private Circle popupProfileCircle;
    @FXML private StackPane popupProfilePhoto;
    @FXML private Button btnDeconnexion;
    @FXML private Button btnFermer;
    @FXML private Label lblPointsFidelite;

    private static Utilisateur utilisateurConnecte;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static void setUtilisateurConnecte(Utilisateur utilisateur) {
        utilisateurConnecte = utilisateur;
        System.out.println("✅ Utilisateur connecté défini: " + utilisateur.getNom() + " (ID: " + utilisateur.getIdUtilisateur() + ")");
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        System.out.println("🔵 Initialisation ClientController...");

        if (utilisateurConnecte != null) {
            System.out.println("✅ Utilisateur trouvé: " + utilisateurConnecte.getNom());
            chargerPhotoUtilisateurConnecte();
            chargerPointsFidelite();

            if (lblWelcomeMessage != null) {
                lblWelcomeMessage.setText("Bonjour " + utilisateurConnecte.getNom() + " !");
            }
        } else {
            System.err.println("❌ Aucun utilisateur connecté lors de l'initialisation !");
        }
    }

    private void chargerPhotoUtilisateurConnecte() {
        if (utilisateurConnecte == null) return;

        String nomUtilisateur = utilisateurConnecte.getNom();
        String photoPath = utilisateurConnecte.getPhoto();

        if (lblProfileName != null) lblProfileName.setText(nomUtilisateur);

        String roleText = "👤 " + (utilisateurConnecte.getRole() != null ?
                utilisateurConnecte.getRole().substring(0, 1).toUpperCase() +
                        utilisateurConnecte.getRole().substring(1) : "Utilisateur");

        if (lblProfileRole != null) lblProfileRole.setText(roleText);

        String initiales = obtenirInitiales(nomUtilisateur);
        boolean photoChargee = false;

        if (photoPath != null && !photoPath.isEmpty()) {
            try {
                File photoFile = new File(photoPath);
                if (photoFile.exists()) {
                    Image profileImage = new Image(photoFile.toURI().toString());
                    appliquerPhotoAuxCercles(profileImage);
                    photoChargee = true;
                    System.out.println("✅ Photo chargée: " + photoPath);
                } else {
                    System.err.println("❌ Fichier photo introuvable: " + photoPath);
                }
            } catch (Exception e) {
                System.err.println("❌ Erreur chargement photo: " + e.getMessage());
            }
        }

        if (!photoChargee) {
            afficherInitiales(initiales);
        }

        if (lblPopupNom != null) lblPopupNom.setText(nomUtilisateur);
        if (lblPopupEmail != null) lblPopupEmail.setText(utilisateurConnecte.getEmail());
        if (lblPopupRole != null) lblPopupRole.setText(roleText);

        if (utilisateurConnecte.getDateNaissance() != null && lblPopupDateNaissance != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            lblPopupDateNaissance.setText(utilisateurConnecte.getDateNaissance().format(formatter));
        }

        if (lblPopupRegion != null) {
            lblPopupRegion.setText(utilisateurConnecte.getRegion() != null ?
                    utilisateurConnecte.getRegion() : "Non spécifié");
        }

        if (!photoChargee && lblPopupInitials != null) {
            lblPopupInitials.setText(initiales);
        }
    }

    private void chargerPointsFidelite() {
        if (utilisateurConnecte == null) {
            System.err.println("❌ Aucun utilisateur connecté");
            return;
        }

        System.out.println("🔄 Chargement des points pour l'utilisateur ID: " + utilisateurConnecte.getIdUtilisateur());

        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.err.println("❌ Connexion à la BD échouée");
                return;
            }

            String query = "SELECT solde FROM PointsSolde WHERE idUtilisateur = ?";
            PreparedStatement pst = null;
            ResultSet rs = null;

            try {
                pst = conn.prepareStatement(query);
                pst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                rs = pst.executeQuery();
            } catch (SQLException e) {
                if (pst != null) pst.close();
                query = "SELECT solde FROM pointssolde WHERE idUtilisateur = ?";
                pst = conn.prepareStatement(query);
                pst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                rs = pst.executeQuery();
            }

            int points = 0;
            if (rs != null && rs.next()) {
                points = rs.getInt("solde");
                System.out.println("✅ Points chargés: " + points);
            } else {
                System.out.println("⚠️ Aucun enregistrement trouvé, création avec 0 points");
                String insertQuery = "INSERT INTO PointsSolde (solde, idUtilisateur) VALUES (0, ?)";
                try (PreparedStatement insertPst = conn.prepareStatement(insertQuery)) {
                    insertPst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                    insertPst.executeUpdate();
                } catch (SQLException e) {
                    insertQuery = "INSERT INTO pointssolde (solde, idUtilisateur) VALUES (0, ?)";
                    try (PreparedStatement insertPst2 = conn.prepareStatement(insertQuery)) {
                        insertPst2.setInt(1, utilisateurConnecte.getIdUtilisateur());
                        insertPst2.executeUpdate();
                    }
                }
            }

            if (lblPointsFidelite != null) {
                lblPointsFidelite.setText(points + " Points");
                System.out.println("✅ Label mis à jour: " + points + " Points");
            } else {
                System.err.println("❌ lblPointsFidelite est NULL !");
            }

            if (rs != null) rs.close();
            if (pst != null) pst.close();

        } catch (Exception e) {
            System.err.println("❌ Erreur chargement points: " + e.getMessage());
            e.printStackTrace();
            if (lblPointsFidelite != null) {
                lblPointsFidelite.setText("0 Points");
            }
        }
    }

    private int obtenirSoldePoints() {
        if (utilisateurConnecte == null) return 0;

        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) return 0;

            String query = "SELECT solde FROM PointsSolde WHERE idUtilisateur = ?";
            PreparedStatement pst = null;
            ResultSet rs = null;

            try {
                pst = conn.prepareStatement(query);
                pst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                rs = pst.executeQuery();
            } catch (SQLException e) {
                if (pst != null) pst.close();
                query = "SELECT solde FROM pointssolde WHERE idUtilisateur = ?";
                pst = conn.prepareStatement(query);
                pst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                rs = pst.executeQuery();
            }

            if (rs != null && rs.next()) {
                int points = rs.getInt("solde");
                if (rs != null) rs.close();
                if (pst != null) pst.close();
                return points;
            }

            if (rs != null) rs.close();
            if (pst != null) pst.close();
            return 0;

        } catch (Exception e) {
            System.err.println("❌ Erreur obtention solde: " + e.getMessage());
            return 0;
        }
    }

    /**
     * Obtient le solde d'argent depuis la table Portefeuille
     */
    private double obtenirSoldeArgent() {
        if (utilisateurConnecte == null) return 0.0;

        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) return 0.0;

            // Vérifier si la table existe
            String checkTableQuery = "SHOW TABLES LIKE 'Portefeuille'";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkTableQuery);
                 ResultSet rsCheck = checkStmt.executeQuery()) {

                if (!rsCheck.next()) {
                    // Créer la table si elle n'existe pas
                    String createTableQuery = """
                        CREATE TABLE IF NOT EXISTS Portefeuille (
                            idUtilisateur INT PRIMARY KEY,
                            solde DECIMAL(10,3) DEFAULT 0.000,
                            FOREIGN KEY (idUtilisateur) REFERENCES utilisateur(idUtilisateur)
                        )
                    """;
                    try (PreparedStatement createStmt = conn.prepareStatement(createTableQuery)) {
                        createStmt.executeUpdate();
                        System.out.println("✅ Table Portefeuille créée");
                    }
                }
            }

            // Récupérer le solde
            String query = "SELECT solde FROM Portefeuille WHERE idUtilisateur = ?";
            try (PreparedStatement pst = conn.prepareStatement(query)) {
                pst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        return rs.getDouble("solde");
                    } else {
                        // Créer une entrée si elle n'existe pas
                        String insertQuery = "INSERT INTO Portefeuille (idUtilisateur, solde) VALUES (?, 0.000)";
                        try (PreparedStatement insertPst = conn.prepareStatement(insertQuery)) {
                            insertPst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                            insertPst.executeUpdate();
                        }
                        return 0.0;
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur obtention solde argent: " + e.getMessage());
            e.printStackTrace();
            return 0.0;
        }
    }

    /**
     * Affiche le solde d'argent disponible depuis les transformations de points
     */
    @FXML
    public void handleAfficherSoldeArgent() {
        double soldeArgent = obtenirSoldeArgent();

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("💰 Mon Portefeuille");
        alert.setHeaderText(null);

        VBox content = new VBox(20);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(30));
        content.setStyle("-fx-background-color: #0a0a0a;");

        Label iconLabel = new Label("💰");
        iconLabel.setStyle("-fx-font-size: 60px;");

        Label amountLabel = new Label(String.format("%.3f DT", soldeArgent));
        amountLabel.setStyle("-fx-font-size: 42px; -fx-font-weight: bold; -fx-text-fill: #FFD700;");

        Label descLabel = new Label("Solde disponible");
        descLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: white;");

        Region separator = new Region();
        separator.setPrefHeight(2);
        separator.setMaxWidth(200);
        separator.setStyle("-fx-background-color: linear-gradient(to right, transparent, #FFD700, transparent);");

        Label infoLabel = new Label("💳 Utilisable pour vos achats");
        infoLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #CE1126; -fx-font-weight: bold;");

        content.getChildren().addAll(iconLabel, amountLabel, descLabel, separator, infoLabel);

        alert.getDialogPane().setContent(content);
        alert.getDialogPane().setStyle("-fx-background-color: #0a0a0a; -fx-background-radius: 20;");
        alert.getDialogPane().setPrefSize(400, 350);

        alert.setOnShowing(e -> {
            Button okButton = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
            if (okButton != null) {
                okButton.setText("✖ Fermer");
                okButton.setStyle(
                        "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                                "-fx-text-fill: white;" +
                                "-fx-font-weight: bold;" +
                                "-fx-font-size: 14px;" +
                                "-fx-padding: 12 30;" +
                                "-fx-background-radius: 20;" +
                                "-fx-cursor: hand;"
                );
            }
        });

        alert.showAndWait();
    }

    @FXML
    public void handleAfficherInfosProgramme() {
        int soldeActuel = obtenirSoldePoints();

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Programme de Fidélité");
        dialog.setHeaderText(null);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #0a0a0a; -fx-background-color: #0a0a0a;");
        scrollPane.setPrefHeight(450);

        VBox mainContainer = new VBox(18);
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPadding(new Insets(25, 35, 25, 35));
        mainContainer.setStyle("-fx-background-color: #0a0a0a;");
        mainContainer.setPrefWidth(500);

        VBox headerBox = new VBox(10);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setStyle(
                "-fx-background-color: linear-gradient(to right, #FFD700, #FFA500);" +
                        "-fx-padding: 18;" +
                        "-fx-background-radius: 15;"
        );

        Label iconLabel = new Label("🏆");
        iconLabel.setStyle("-fx-font-size: 40px;");

        Label titleLabel = new Label("Programme de Fidélité");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1a0000;");

        Label pointsLabel = new Label("Solde : " + soldeActuel + " Points");
        pointsLabel.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #CE1126;");

        headerBox.getChildren().addAll(iconLabel, titleLabel, pointsLabel);
        mainContainer.getChildren().add(headerBox);

        VBox earnSection = new VBox(8);
        earnSection.setAlignment(Pos.CENTER_LEFT);
        earnSection.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #1a0000, #0a0a0a);" +
                        "-fx-padding: 18;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #CE1126;" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 12;"
        );

        Label earnTitle = new Label("💰 Comment gagner ?");
        earnTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #FFD700;");

        Label earn1 = new Label("✓ 10 pts / 10 DT dépensés");
        earn1.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        Label earn2 = new Label("✓ 50 pts bonus inscription");
        earn2.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        Label earn3 = new Label("✓ Points x2 événements");
        earn3.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        Label earn4 = new Label("✓ 100 pts / parrainage");
        earn4.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        earnSection.getChildren().addAll(earnTitle, earn1, earn2, earn3, earn4);
        mainContainer.getChildren().add(earnSection);

        VBox useSection = new VBox(8);
        useSection.setAlignment(Pos.CENTER_LEFT);
        useSection.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #1a0000, #0a0a0a);" +
                        "-fx-padding: 18;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #CE1126;" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 12;"
        );

        Label useTitle = new Label("🎁 Comment utiliser ?");
        useTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #FFD700;");

        Label use1 = new Label("✓ 100 pts = 5 DT");
        use1.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        Label use2 = new Label("✓ 200 pts = 12 DT");
        use2.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        Label use3 = new Label("✓ 500 pts = 35 DT");
        use3.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        Label use4 = new Label("✓ 1000 pts = 80 DT");
        use4.setStyle("-fx-font-size: 12px; -fx-text-fill: white;");

        useSection.getChildren().addAll(useTitle, use1, use2, use3, use4);
        mainContainer.getChildren().add(useSection);

        Label noteLabel = new Label("📌 Points illimités !");
        noteLabel.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #FFD700;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10;" +
                        "-fx-border-color: #FFD700;" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 8;" +
                        "-fx-background-radius: 8;"
        );
        mainContainer.getChildren().add(noteLabel);

        scrollPane.setContent(mainContainer);

        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setStyle("-fx-background-color: #0a0a0a; -fx-background-radius: 20;");
        dialog.getDialogPane().setPrefSize(550, 500);

        ButtonType closeButtonType = new ButtonType("✖ Fermer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().add(closeButtonType);

        dialog.setOnShowing(e -> {
            Button closeButton = (Button) dialog.getDialogPane().lookupButton(closeButtonType);
            if (closeButton != null) {
                closeButton.setStyle(
                        "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                                "-fx-text-fill: white;" +
                                "-fx-font-weight: bold;" +
                                "-fx-font-size: 14px;" +
                                "-fx-padding: 10 30;" +
                                "-fx-background-radius: 20;" +
                                "-fx-cursor: hand;" +
                                "-fx-effect: dropshadow(gaussian, rgba(206,17,38,0.5), 10, 0, 0, 3);"
                );
            }
        });

        dialog.showAndWait();
    }

    @FXML
    public void handleUtiliserPoints() {
        int soldeActuel = obtenirSoldePoints();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Utiliser mes points");
        dialog.setHeaderText(null);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #0a0a0a; -fx-background-color: #0a0a0a;");
        scrollPane.setPrefHeight(450);

        VBox mainContainer = new VBox(18);
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPadding(new Insets(25, 35, 25, 35));
        mainContainer.setStyle("-fx-background-color: #0a0a0a;");
        mainContainer.setPrefWidth(500);

        VBox headerBox = new VBox(10);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setStyle(
                "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                        "-fx-padding: 18;" +
                        "-fx-background-radius: 15;"
        );

        Label iconLabel = new Label("🔄");
        iconLabel.setStyle("-fx-font-size: 40px;");

        Label titleLabel = new Label("Transformer vos points");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");

        Label pointsLabel = new Label("Solde : " + soldeActuel + " Points");
        pointsLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #FFD700;");

        headerBox.getChildren().addAll(iconLabel, titleLabel, pointsLabel);
        mainContainer.getChildren().add(headerBox);

        VBox optionsBox = new VBox(12);
        optionsBox.setAlignment(Pos.CENTER);

        Button option1 = createTransformButtonCompact("100 Points → 5 DT", 100, 5.0, soldeActuel, dialog);
        Button option2 = createTransformButtonCompact("200 Points → 12 DT", 200, 12.0, soldeActuel, dialog);
        Button option3 = createTransformButtonCompact("500 Points → 35 DT", 500, 35.0, soldeActuel, dialog);
        Button option4 = createTransformButtonCompact("1000 Points → 80 DT", 1000, 80.0, soldeActuel, dialog);

        optionsBox.getChildren().addAll(option1, option2, option3, option4);
        mainContainer.getChildren().add(optionsBox);

        if (soldeActuel < 100) {
            Label insufficientLabel = new Label("⚠️ Minimum 100 points requis");
            insufficientLabel.setStyle(
                    "-fx-font-size: 12px;" +
                            "-fx-text-fill: #FFA500;" +
                            "-fx-font-weight: bold;" +
                            "-fx-padding: 12;" +
                            "-fx-border-color: #FFA500;" +
                            "-fx-border-width: 2;" +
                            "-fx-border-radius: 8;" +
                            "-fx-background-radius: 8;"
            );
            mainContainer.getChildren().add(insufficientLabel);
        }

        scrollPane.setContent(mainContainer);

        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setStyle("-fx-background-color: #0a0a0a; -fx-background-radius: 20;");
        dialog.getDialogPane().setPrefSize(550, 520);

        ButtonType closeButtonType = new ButtonType("✖ Fermer", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeButtonType);

        dialog.setOnShowing(e -> {
            Button closeButton = (Button) dialog.getDialogPane().lookupButton(closeButtonType);
            if (closeButton != null) {
                closeButton.setStyle(
                        "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                                "-fx-text-fill: white;" +
                                "-fx-font-weight: bold;" +
                                "-fx-font-size: 14px;" +
                                "-fx-padding: 10 30;" +
                                "-fx-background-radius: 20;" +
                                "-fx-cursor: hand;" +
                                "-fx-effect: dropshadow(gaussian, rgba(206,17,38,0.5), 10, 0, 0, 3);"
                );
            }
        });

        dialog.showAndWait();
    }

    private Button createTransformButtonCompact(String title, int pointsRequired,
                                                double reductionAmount, int currentBalance, Dialog<ButtonType> parentDialog) {
        VBox buttonContent = new VBox(6);
        buttonContent.setAlignment(Pos.CENTER);
        buttonContent.setPadding(new Insets(12, 20, 12, 20));

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: white;");

        buttonContent.getChildren().add(titleLabel);

        Button button = new Button();
        button.setGraphic(buttonContent);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(50);

        boolean hasEnoughPoints = currentBalance >= pointsRequired;

        if (hasEnoughPoints) {
            button.setStyle(
                    "-fx-background-color: linear-gradient(to bottom, #1a0000, #0a0a0a);" +
                            "-fx-border-color: #FFD700;" +
                            "-fx-border-width: 2;" +
                            "-fx-border-radius: 12;" +
                            "-fx-background-radius: 12;" +
                            "-fx-cursor: hand;" +
                            "-fx-effect: dropshadow(gaussian, rgba(255,215,0,0.4), 10, 0, 0, 3);"
            );

            button.setOnMouseEntered(e -> button.setStyle(
                    "-fx-background-color: linear-gradient(to right, #FFD700, #FFA500);" +
                            "-fx-border-color: white;" +
                            "-fx-border-width: 2;" +
                            "-fx-border-radius: 12;" +
                            "-fx-background-radius: 12;" +
                            "-fx-cursor: hand;" +
                            "-fx-effect: dropshadow(gaussian, rgba(255,215,0,0.8), 12, 0, 0, 4);"
            ));

            button.setOnMouseExited(e -> button.setStyle(
                    "-fx-background-color: linear-gradient(to bottom, #1a0000, #0a0a0a);" +
                            "-fx-border-color: #FFD700;" +
                            "-fx-border-width: 2;" +
                            "-fx-border-radius: 12;" +
                            "-fx-background-radius: 12;" +
                            "-fx-cursor: hand;" +
                            "-fx-effect: dropshadow(gaussian, rgba(255,215,0,0.4), 10, 0, 0, 3);"
            ));

            button.setOnAction(e -> {
                transformerPoints(pointsRequired, reductionAmount, parentDialog);
            });
        } else {
            button.setStyle(
                    "-fx-background-color: #1a1a1a;" +
                            "-fx-border-color: #666666;" +
                            "-fx-border-width: 2;" +
                            "-fx-border-radius: 12;" +
                            "-fx-background-radius: 12;" +
                            "-fx-opacity: 0.5;"
            );
            button.setDisable(true);

            Label insufficientLabel = new Label("❌ Insuffisant");
            insufficientLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #FF6B6B; -fx-font-weight: bold;");
            buttonContent.getChildren().add(insufficientLabel);
        }

        return button;
    }

    private void transformerPoints(int pointsToDeduct, double reductionAmount, Dialog<ButtonType> parentDialog) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirmer");
        confirmAlert.setHeaderText("Transformer " + pointsToDeduct + " pts en " + reductionAmount + " DT ?");
        confirmAlert.setContentText("Action irréversible. Continuer ?");

        Optional<ButtonType> result = confirmAlert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection()) {
                if (conn == null) {
                    showErrorAlert("Erreur de connexion");
                    return;
                }

                // 1️⃣ Déduire les points
                String updatePointsQuery = "UPDATE PointsSolde SET solde = solde - ? WHERE idUtilisateur = ?";
                try (PreparedStatement pst = conn.prepareStatement(updatePointsQuery)) {
                    pst.setInt(1, pointsToDeduct);
                    pst.setInt(2, utilisateurConnecte.getIdUtilisateur());
                    pst.executeUpdate();
                    System.out.println("✅ Points déduits");
                } catch (SQLException e) {
                    updatePointsQuery = "UPDATE pointssolde SET solde = solde - ? WHERE idUtilisateur = ?";
                    try (PreparedStatement pst = conn.prepareStatement(updatePointsQuery)) {
                        pst.setInt(1, pointsToDeduct);
                        pst.setInt(2, utilisateurConnecte.getIdUtilisateur());
                        pst.executeUpdate();
                    }
                }

                // 2️⃣ Ajouter l'argent au portefeuille
                String updateWalletQuery = "UPDATE Portefeuille SET solde = solde + ? WHERE idUtilisateur = ?";
                try (PreparedStatement pstWallet = conn.prepareStatement(updateWalletQuery)) {
                    pstWallet.setDouble(1, reductionAmount);
                    pstWallet.setInt(2, utilisateurConnecte.getIdUtilisateur());
                    int rows = pstWallet.executeUpdate();

                    if (rows == 0) {
                        // Créer l'entrée si elle n'existe pas
                        String insertWalletQuery = "INSERT INTO Portefeuille (idUtilisateur, solde) VALUES (?, ?)";
                        try (PreparedStatement insertPst = conn.prepareStatement(insertWalletQuery)) {
                            insertPst.setInt(1, utilisateurConnecte.getIdUtilisateur());
                            insertPst.setDouble(2, reductionAmount);
                            insertPst.executeUpdate();
                        }
                    }
                    System.out.println("✅ Argent ajouté au portefeuille: " + reductionAmount + " DT");
                }

                // 3️⃣ Actualiser l'affichage
                chargerPointsFidelite();
                parentDialog.close();

                // 4️⃣ Afficher le nouveau solde
                double nouveauSolde = obtenirSoldeArgent();

                Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                successAlert.setTitle("Succès !");
                successAlert.setHeaderText(null);

                VBox content = new VBox(15);
                content.setAlignment(Pos.CENTER);
                content.setPadding(new Insets(25));
                content.setStyle("-fx-background-color: #0a0a0a;");

                Label successIcon = new Label("✅");
                successIcon.setStyle("-fx-font-size: 50px;");

                Label successTitle = new Label("Points transformés !");
                successTitle.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #51cf66;");

                Label amountLabel = new Label("+ " + String.format("%.3f DT", reductionAmount));
                amountLabel.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #FFD700;");

                Region separator = new Region();
                separator.setPrefHeight(2);
                separator.setMaxWidth(250);
                separator.setStyle("-fx-background-color: linear-gradient(to right, transparent, #FFD700, transparent);");

                Label walletLabel = new Label("💰 Nouveau solde: " + String.format("%.3f DT", nouveauSolde));
                walletLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: white; -fx-font-weight: bold;");

                Label infoLabel = new Label("Utilisable immédiatement pour vos achats");
                infoLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #CE1126;");

                content.getChildren().addAll(successIcon, successTitle, amountLabel, separator, walletLabel, infoLabel);

                successAlert.getDialogPane().setContent(content);
                successAlert.getDialogPane().setStyle("-fx-background-color: #0a0a0a; -fx-background-radius: 20;");
                successAlert.getDialogPane().setPrefSize(450, 380);

                successAlert.setOnShowing(e -> {
                    Button okButton = (Button) successAlert.getDialogPane().lookupButton(ButtonType.OK);
                    if (okButton != null) {
                        okButton.setText("✖ Fermer");
                        okButton.setStyle(
                                "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                                        "-fx-text-fill: white;" +
                                        "-fx-font-weight: bold;" +
                                        "-fx-font-size: 14px;" +
                                        "-fx-padding: 12 30;" +
                                        "-fx-background-radius: 20;" +
                                        "-fx-cursor: hand;"
                        );
                    }
                });

                successAlert.showAndWait();

            } catch (Exception e) {
                System.err.println("❌ Erreur transformation: " + e.getMessage());
                e.printStackTrace();
                showErrorAlert("Erreur de transformation");
            }
        }
    }

    private void showErrorAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    public void handleFermerFenetre() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Quitter");
        alert.setHeaderText("Voulez-vous vraiment quitter ?");
        alert.setContentText("L'application va se fermer.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            System.out.println("✅ Fermeture");
            System.exit(0);
        }
    }

    @FXML
    public void handleModifierProfil() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("✏️ Modifier le profil");
        dialog.setHeaderText(null);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #0a0a0a; -fx-background-color: #0a0a0a;");
        scrollPane.setPrefHeight(600);

        VBox mainContainer = new VBox(20);
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPadding(new Insets(30, 40, 30, 40));
        mainContainer.setStyle("-fx-background-color: #0a0a0a;");
        mainContainer.setPrefWidth(550);

        VBox headerBox = new VBox(12);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setStyle(
                "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                        "-fx-padding: 25;" +
                        "-fx-background-radius: 15;"
        );

        Label iconLabel = new Label("✏️");
        iconLabel.setStyle("-fx-font-size: 45px;");

        Label titleLabel = new Label("Modifier vos informations");
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        headerBox.getChildren().addAll(iconLabel, titleLabel);
        mainContainer.getChildren().add(headerBox);

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(20);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(20, 0, 20, 0));

        String labelStyle = "-fx-text-fill: #CE1126; -fx-font-weight: bold; -fx-font-size: 14px;";

        String fieldStyle =
                "-fx-background-color: #1a0000;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 13px;" +
                        "-fx-padding: 12;" +
                        "-fx-background-radius: 10;" +
                        "-fx-border-color: #CE1126;" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 10;";

        Label lblNom = new Label("Nom complet *");
        lblNom.setStyle(labelStyle);
        TextField txtNom = new TextField(utilisateurConnecte.getNom());
        txtNom.setStyle(fieldStyle);
        txtNom.setPromptText("Entrez votre nom complet");
        grid.add(lblNom, 0, 0);
        grid.add(txtNom, 1, 0);

        Label lblEmail = new Label("Email *");
        lblEmail.setStyle(labelStyle);
        TextField txtEmail = new TextField(utilisateurConnecte.getEmail());
        txtEmail.setStyle(fieldStyle);
        txtEmail.setPromptText("exemple@email.com");
        grid.add(lblEmail, 0, 1);
        grid.add(txtEmail, 1, 1);

        Label lblRegion = new Label("Région");
        lblRegion.setStyle(labelStyle);

        ComboBox<String> cmbRegion = new ComboBox<>();
        cmbRegion.getItems().addAll(
                "Tunis", "Ariana", "Ben Arous", "Manouba",
                "Nabeul", "Zaghouan", "Bizerte", "Béja",
                "Jendouba", "Kef", "Siliana", "Kairouan",
                "Kasserine", "Sidi Bouzid", "Sousse", "Monastir",
                "Mahdia", "Sfax", "Gafsa", "Tozeur",
                "Kebili", "Gabès", "Medenine", "Tataouine"
        );
        cmbRegion.setValue(utilisateurConnecte.getRegion() != null ? utilisateurConnecte.getRegion() : "Tunis");
        cmbRegion.setStyle(fieldStyle + " -fx-prompt-text-fill: #CE1126;");
        grid.add(lblRegion, 0, 2);
        grid.add(cmbRegion, 1, 2);

        Label lblDate = new Label("Date de naissance");
        lblDate.setStyle(labelStyle);

        DatePicker datePicker = new DatePicker();
        if (utilisateurConnecte.getDateNaissance() != null) {
            datePicker.setValue(utilisateurConnecte.getDateNaissance());
        }
        datePicker.setStyle(fieldStyle);
        grid.add(lblDate, 0, 3);
        grid.add(datePicker, 1, 3);

        Label lblPhoto = new Label("Photo de profil");
        lblPhoto.setStyle(labelStyle);

        VBox photoBox = new VBox(10);
        photoBox.setAlignment(Pos.CENTER_LEFT);

        Label photoLabel = new Label("Aucune photo sélectionnée");
        photoLabel.setStyle("-fx-text-fill: white; -fx-font-size: 12px;");

        final File[] selectedFile = {null};

        Button btnPhoto = new Button("📷 Choisir une photo");
        btnPhoto.setStyle(
                "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: 13px;" +
                        "-fx-padding: 10 20;" +
                        "-fx-background-radius: 10;" +
                        "-fx-cursor: hand;" +
                        "-fx-effect: dropshadow(gaussian, rgba(206,17,38,0.5), 8, 0, 0, 3);"
        );

        btnPhoto.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Choisir une photo de profil");
            fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
            );

            File file = fileChooser.showOpenDialog(dialog.getOwner());
            if (file != null) {
                selectedFile[0] = file;
                photoLabel.setText("✅ " + file.getName());
                photoLabel.setStyle("-fx-text-fill: #FFD700; -fx-font-size: 12px; -fx-font-weight: bold;");
            }
        });

        photoBox.getChildren().addAll(btnPhoto, photoLabel);
        grid.add(lblPhoto, 0, 4);
        grid.add(photoBox, 1, 4);

        mainContainer.getChildren().add(grid);

        scrollPane.setContent(mainContainer);
        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setStyle("-fx-background-color: #0a0a0a; -fx-background-radius: 20;");
        dialog.getDialogPane().setPrefSize(600, 650);

        ButtonType saveButtonType = new ButtonType("✅ Enregistrer", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("✖ Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        dialog.setOnShowing(e -> {
            Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);
            Button cancelButton = (Button) dialog.getDialogPane().lookupButton(cancelButtonType);

            if (saveButton != null) {
                saveButton.setStyle(
                        "-fx-background-color: linear-gradient(to right, #CE1126, #8B0000);" +
                                "-fx-text-fill: white;" +
                                "-fx-font-weight: bold;" +
                                "-fx-font-size: 14px;" +
                                "-fx-padding: 12 35;" +
                                "-fx-background-radius: 20;" +
                                "-fx-cursor: hand;" +
                                "-fx-effect: dropshadow(gaussian, rgba(206,17,38,0.6), 10, 0, 0, 3);"
                );
            }

            if (cancelButton != null) {
                cancelButton.setStyle(
                        "-fx-background-color: transparent;" +
                                "-fx-text-fill: white;" +
                                "-fx-font-weight: bold;" +
                                "-fx-font-size: 14px;" +
                                "-fx-padding: 12 35;" +
                                "-fx-background-radius: 20;" +
                                "-fx-border-color: #CE1126;" +
                                "-fx-border-width: 2;" +
                                "-fx-border-radius: 20;" +
                                "-fx-cursor: hand;"
                );
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == saveButtonType) {
            String nouveauNom = txtNom.getText().trim();
            String nouvelEmail = txtEmail.getText().trim();
            String nouvelleRegion = cmbRegion.getValue();
            LocalDate nouvelleDate = datePicker.getValue();

            if (nouveauNom.isEmpty()) {
                showStyledAlert("Erreur", "❌ Le nom est obligatoire", Alert.AlertType.ERROR);
                return;
            }

            if (nouveauNom.length() < 3) {
                showStyledAlert("Erreur", "❌ Le nom doit contenir au moins 3 caractères", Alert.AlertType.ERROR);
                return;
            }

            if (nouvelEmail.isEmpty()) {
                showStyledAlert("Erreur", "❌ L'email est obligatoire", Alert.AlertType.ERROR);
                return;
            }

            if (!EMAIL_PATTERN.matcher(nouvelEmail).matches()) {
                showStyledAlert("Erreur", "❌ Format d'email invalide", Alert.AlertType.ERROR);
                return;
            }

            if (nouvelleDate != null && nouvelleDate.isAfter(LocalDate.now())) {
                showStyledAlert("Erreur", "❌ La date de naissance ne peut pas être dans le futur", Alert.AlertType.ERROR);
                return;
            }

            String nouveauCheminPhoto = utilisateurConnecte.getPhoto();

            if (selectedFile[0] != null) {
                try {
                    String uploadDir = "uploads/profiles/";
                    File uploadDirFile = new File(uploadDir);
                    if (!uploadDirFile.exists()) {
                        uploadDirFile.mkdirs();
                    }

                    String fileName = "profile_" + utilisateurConnecte.getIdUtilisateur() + "_" +
                            System.currentTimeMillis() +
                            selectedFile[0].getName().substring(selectedFile[0].getName().lastIndexOf("."));

                    Path destination = Paths.get(uploadDir + fileName);
                    Files.copy(selectedFile[0].toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
                    nouveauCheminPhoto = destination.toString();

                    System.out.println("✅ Photo sauvegardée: " + nouveauCheminPhoto);
                } catch (IOException e) {
                    System.err.println("❌ Erreur sauvegarde photo: " + e.getMessage());
                    e.printStackTrace();
                }
            }

            try (Connection conn = DBConnection.getConnection()) {
                String query = "UPDATE utilisateur SET nom = ?, email = ?, region = ?, dateNaissance = ?, photo = ? WHERE idUtilisateur = ?";
                try (PreparedStatement pst = conn.prepareStatement(query)) {
                    pst.setString(1, nouveauNom);
                    pst.setString(2, nouvelEmail);
                    pst.setString(3, nouvelleRegion);
                    pst.setObject(4, nouvelleDate);
                    pst.setString(5, nouveauCheminPhoto);
                    pst.setInt(6, utilisateurConnecte.getIdUtilisateur());

                    int rowsAffected = pst.executeUpdate();

                    if (rowsAffected > 0) {
                        utilisateurConnecte.setNom(nouveauNom);
                        utilisateurConnecte.setEmail(nouvelEmail);
                        utilisateurConnecte.setRegion(nouvelleRegion);
                        utilisateurConnecte.setDateNaissance(nouvelleDate);
                        utilisateurConnecte.setPhoto(nouveauCheminPhoto);

                        chargerPhotoUtilisateurConnecte();

                        showStyledAlert("Succès", "✅ Profil mis à jour avec succès !", Alert.AlertType.INFORMATION);

                        overlayPane.setVisible(false);
                    }
                }
            } catch (Exception e) {
                System.err.println("❌ Erreur MAJ: " + e.getMessage());
                e.printStackTrace();
                showStyledAlert("Erreur", "❌ Erreur lors de la mise à jour du profil", Alert.AlertType.ERROR);
            }
        }
    }

    private void showStyledAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.setStyle(
                "-fx-background-color: #0a0a0a;" +
                        "-fx-border-color: #CE1126;" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 15;"
        );

        alert.showAndWait();
    }

    private String obtenirInitiales(String nom) {
        if (nom == null || nom.trim().isEmpty()) {
            return "??";
        }

        String[] parts = nom.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        } else {
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
        }
    }

    private void appliquerPhotoAuxCercles(Image image) {
        ImagePattern pattern = new ImagePattern(image);

        if (sidebarProfileCircle != null) {
            sidebarProfileCircle.setFill(pattern);
        }
        if (headerProfileCircle != null) {
            headerProfileCircle.setFill(pattern);
        }
        if (popupProfileCircle != null) {
            popupProfileCircle.setFill(pattern);
        }

        if (lblProfileInitials != null) lblProfileInitials.setVisible(false);
        if (lblHeaderProfileInitials != null) lblHeaderProfileInitials.setVisible(false);
        if (lblPopupInitials != null) lblPopupInitials.setVisible(false);
    }

    private void afficherInitiales(String initiales) {
        if (lblProfileInitials != null) {
            lblProfileInitials.setText(initiales);
            lblProfileInitials.setVisible(true);
        }
        if (lblHeaderProfileInitials != null) {
            lblHeaderProfileInitials.setText(initiales);
            lblHeaderProfileInitials.setVisible(true);
        }
        if (lblPopupInitials != null) {
            lblPopupInitials.setText(initiales);
            lblPopupInitials.setVisible(true);
        }
    }

    @FXML
    public void handleShowProfilePopup() {
        overlayPane.setVisible(true);
    }

    @FXML
    public void handleCloseProfilePopup() {
        overlayPane.setVisible(false);
    }

    @FXML
    public void consumeEvent(MouseEvent event) {
        event.consume();
    }

    @FXML
    public void handleModifierProfilFromPopup() {
        handleModifierProfil();
    }

    @FXML
    public void handleDeconnexion() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Déconnexion");
        alert.setHeaderText("Voulez-vous vous déconnecter ?");
        alert.setContentText("Vous devrez vous reconnecter.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/x404/kouldyeri/view/LoginView.fxml"));
                Parent root = loader.load();

                Stage stage = (Stage) btnDeconnexion.getScene().getWindow();
                stage.setScene(new Scene(root));
                stage.setTitle("KoulDyeri - Connexion");
                stage.centerOnScreen();

                utilisateurConnecte = null;
                System.out.println("✅ Déconnexion");

            } catch (IOException e) {
                System.err.println("❌ Erreur déconnexion: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}