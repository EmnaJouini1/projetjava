package x404.kouldyeri.controller;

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
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import x404.kouldyeri.model.Utilisateur;
import x404.kouldyeri.util.DBConnection;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class UtilisateurController implements Initializable {

    @FXML private TableView<Utilisateur> tableUtilisateurs;
    @FXML private TableColumn<Utilisateur, Integer> colId;
    @FXML private TableColumn<Utilisateur, String> colNom;
    @FXML private TableColumn<Utilisateur, String> colEmail;
    @FXML private TableColumn<Utilisateur, LocalDate> colDateNaissance;
    @FXML private TableColumn<Utilisateur, String> colRegion;
    @FXML private TableColumn<Utilisateur, String> colRole;
    @FXML private TableColumn<Utilisateur, Integer> colPoints;  // NOUVELLE COLONNE
    @FXML private TableColumn<Utilisateur, Void> colActions;
    @FXML private TableColumn<Utilisateur, Void> colPhoto;
    @FXML private TextField searchField;
    @FXML private Button btnAjouter;
    @FXML private Button btnDeconnexion;
    @FXML private Label lblTotalUsers;
    @FXML private Label lblTotalAdmins;
    @FXML private Label lblTotalRegular;
    @FXML private Label lblProfileName;
    @FXML private Label lblProfileRole;
    @FXML private Label lblProfileInitials;
    @FXML private Circle sidebarProfileCircle;
    @FXML private Circle headerProfileCircle;
    @FXML private Label lblHeaderProfileInitials;
    @FXML private StackPane profileIcon;
    @FXML private StackPane overlayPane;
    @FXML private VBox profilePopup;
    @FXML private Label lblPopupNom;
    @FXML private Label lblPopupEmail;
    @FXML private Label lblPopupDateNaissance;
    @FXML private Label lblPopupRegion;
    @FXML private Label lblPopupRole;
    @FXML private Label lblPopupId;
    @FXML private Label lblPopupInitials;
    @FXML private Circle popupProfileCircle;
    @FXML private VBox mainView;

    private ObservableList<Utilisateur> utilisateursList = FXCollections.observableArrayList();
    private ObservableList<Utilisateur> filteredList = FXCollections.observableArrayList();
    private static Utilisateur utilisateurConnecte;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static void setUtilisateurConnecte(Utilisateur utilisateur) {
        utilisateurConnecte = utilisateur;
        System.out.println("✅ Admin connecté: " + utilisateur.getNom());
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupTableColumns();
        chargerUtilisateurs();
        mettreAJourStatistiques();

        if (utilisateurConnecte != null) {
            chargerProfilAdmin();
        }
    }

    private void chargerProfilAdmin() {
        String nom = utilisateurConnecte.getNom();
        String role = utilisateurConnecte.getRole();
        String initiales = obtenirInitiales(nom);

        if (lblProfileName != null) lblProfileName.setText(nom);
        if (lblProfileRole != null) lblProfileRole.setText(role != null ? role.substring(0, 1).toUpperCase() + role.substring(1) : "Admin");
        if (lblProfileInitials != null) lblProfileInitials.setText(initiales);
        if (lblHeaderProfileInitials != null) lblHeaderProfileInitials.setText(initiales);

        String photoPath = utilisateurConnecte.getPhoto();
        if (photoPath != null && !photoPath.isEmpty()) {
            try {
                File photoFile = new File(photoPath);
                if (photoFile.exists()) {
                    Image profileImage = new Image(photoFile.toURI().toString());
                    ImagePattern pattern = new ImagePattern(profileImage);
                    if (sidebarProfileCircle != null) sidebarProfileCircle.setFill(pattern);
                    if (headerProfileCircle != null) headerProfileCircle.setFill(pattern);
                    if (lblProfileInitials != null) lblProfileInitials.setVisible(false);
                    if (lblHeaderProfileInitials != null) lblHeaderProfileInitials.setVisible(false);
                }
            } catch (Exception e) {
                System.err.println("❌ Erreur chargement photo: " + e.getMessage());
            }
        }
    }

    private void setupTableColumns() {
        colId.setCellValueFactory(new PropertyValueFactory<>("idUtilisateur"));
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colDateNaissance.setCellValueFactory(new PropertyValueFactory<>("dateNaissance"));
        colRegion.setCellValueFactory(new PropertyValueFactory<>("region"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colPoints.setCellValueFactory(new PropertyValueFactory<>("pointsFidelite")); // NOUVELLE COLONNE

        colDateNaissance.setCellFactory(column -> new TableCell<Utilisateur, LocalDate>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.format(formatter));
            }
        });

        colRole.setCellFactory(column -> new TableCell<Utilisateur, String>() {
            @Override
            protected void updateItem(String role, boolean empty) {
                super.updateItem(role, empty);
                if (empty || role == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label roleLabel = new Label(role.toUpperCase());
                    if (role.equalsIgnoreCase("admin")) {
                        roleLabel.setStyle("-fx-background-color: #CE1126; -fx-text-fill: white; -fx-padding: 5 12; -fx-background-radius: 12; -fx-font-weight: bold; -fx-font-size: 11px;");
                    } else {
                        roleLabel.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-padding: 5 12; -fx-background-radius: 12; -fx-font-weight: bold; -fx-font-size: 11px;");
                    }
                    setGraphic(roleLabel);
                }
            }
        });

        // COLONNE POINTS STYLÉE AVEC BADGE DORÉ
        colPoints.setCellFactory(column -> new TableCell<Utilisateur, Integer>() {
            @Override
            protected void updateItem(Integer points, boolean empty) {
                super.updateItem(points, empty);
                if (empty || points == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    HBox pointsBox = new HBox(5);
                    pointsBox.setAlignment(Pos.CENTER);

                    Label trophyIcon = new Label("🏆");
                    trophyIcon.setStyle("-fx-font-size: 16px;");

                    Label pointsLabel = new Label(String.valueOf(points));
                    pointsLabel.setStyle("-fx-background-color: linear-gradient(to right, #FFD700, #FFA500); -fx-text-fill: #1a0000; -fx-padding: 4 10; -fx-background-radius: 10; -fx-font-weight: bold; -fx-font-size: 12px;");

                    pointsBox.getChildren().addAll(trophyIcon, pointsLabel);
                    setGraphic(pointsBox);
                }
            }
        });

        colPhoto.setCellFactory(column -> new TableCell<Utilisateur, Void>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Utilisateur user = getTableView().getItems().get(getIndex());
                    Circle photoCircle = new Circle(25);

                    if (user.getPhoto() != null && !user.getPhoto().isEmpty()) {
                        try {
                            File photoFile = new File(user.getPhoto());
                            if (photoFile.exists()) {
                                Image image = new Image(photoFile.toURI().toString());
                                photoCircle.setFill(new ImagePattern(image));
                            } else {
                                photoCircle.setFill(Color.web("#CE1126"));
                            }
                        } catch (Exception e) {
                            photoCircle.setFill(Color.web("#CE1126"));
                        }
                    } else {
                        photoCircle.setFill(Color.web("#CE1126"));
                    }

                    photoCircle.setStroke(Color.web("#CE1126"));
                    photoCircle.setStrokeWidth(2);
                    setGraphic(photoCircle);
                }
            }
        });

        colActions.setCellFactory(column -> new TableCell<Utilisateur, Void>() {
            private final Button btnModifier = new Button("✏️");
            private final Button btnSupprimer = new Button("🗑️");

            {
                btnModifier.setStyle("-fx-background-color: #ffc107; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 6 12; -fx-background-radius: 6; -fx-cursor: hand;");
                btnSupprimer.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 6 12; -fx-background-radius: 6; -fx-cursor: hand;");

                btnModifier.setOnAction(event -> {
                    Utilisateur user = getTableView().getItems().get(getIndex());
                    handleModifier(user);
                });

                btnSupprimer.setOnAction(event -> {
                    Utilisateur user = getTableView().getItems().get(getIndex());
                    handleSupprimer(user);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    HBox buttons = new HBox(8, btnModifier, btnSupprimer);
                    buttons.setAlignment(Pos.CENTER);
                    setGraphic(buttons);
                }
            }
        });
    }

    private String obtenirInitiales(String nom) {
        if (nom == null || nom.trim().isEmpty()) return "??";
        String[] parts = nom.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        } else {
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
        }
    }

    private void chargerUtilisateurs() {
        utilisateursList.clear();
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM utilisateur ORDER BY idUtilisateur DESC")) {

            while (rs.next()) {
                Utilisateur user = new Utilisateur();
                user.setIdUtilisateur(rs.getInt("idUtilisateur"));
                user.setNom(rs.getString("nom"));
                user.setEmail(rs.getString("email"));

                Date dateNaissance = rs.getDate("dateNaissance");
                if (dateNaissance != null) {
                    user.setDateNaissance(dateNaissance.toLocalDate());
                }

                user.setRegion(rs.getString("region"));
                user.setRole(rs.getString("role"));
                user.setPhoto(rs.getString("photo"));

                // CHARGER LES POINTS DE FIDÉLITÉ
                int points = obtenirPointsUtilisateur(conn, user.getIdUtilisateur());
                user.setPointsFidelite(points);

                utilisateursList.add(user);
            }

            filteredList.setAll(utilisateursList);
            tableUtilisateurs.setItems(filteredList);
            System.out.println("✅ " + utilisateursList.size() + " utilisateurs chargés");

        } catch (Exception e) {
            System.err.println("❌ Erreur chargement: " + e.getMessage());
            e.printStackTrace();
            showAlert("Erreur", "Impossible de charger les utilisateurs", Alert.AlertType.ERROR);
        }
    }

    // MÉTHODE POUR OBTENIR LES POINTS D'UN UTILISATEUR
    private int obtenirPointsUtilisateur(Connection conn, int idUtilisateur) {
        String query = "SELECT solde FROM PointsSolde WHERE idUtilisateur = ?";

        try (PreparedStatement pst = conn.prepareStatement(query)) {
            pst.setInt(1, idUtilisateur);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("solde");
                }
            }
        } catch (SQLException e) {
            // Essayer avec minuscules
            query = "SELECT solde FROM pointssolde WHERE idUtilisateur = ?";
            try (PreparedStatement pst = conn.prepareStatement(query)) {
                pst.setInt(1, idUtilisateur);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("solde");
                    }
                }
            } catch (SQLException ex) {
                // Ignorer
            }
        }

        return 0; // Par défaut
    }

    private void mettreAJourStatistiques() {
        int total = utilisateursList.size();
        long admins = utilisateursList.stream().filter(u -> "admin".equalsIgnoreCase(u.getRole())).count();
        long regular = total - admins;

        if (lblTotalUsers != null) lblTotalUsers.setText(String.valueOf(total));
        if (lblTotalAdmins != null) lblTotalAdmins.setText(String.valueOf(admins));
        if (lblTotalRegular != null) lblTotalRegular.setText(String.valueOf(regular));
    }

    @FXML
    public void handleRechercher(KeyEvent event) {
        String searchText = searchField.getText().toLowerCase().trim();

        if (searchText.isEmpty()) {
            filteredList.setAll(utilisateursList);
        } else {
            filteredList.clear();
            for (Utilisateur user : utilisateursList) {
                if (user.getNom().toLowerCase().contains(searchText) ||
                        user.getEmail().toLowerCase().contains(searchText) ||
                        (user.getRegion() != null && user.getRegion().toLowerCase().contains(searchText)) ||
                        user.getRole().toLowerCase().contains(searchText)) {
                    filteredList.add(user);
                }
            }
        }

        tableUtilisateurs.setItems(filteredList);
    }

    @FXML
    public void handleActualiser() {
        searchField.clear();
        chargerUtilisateurs();
        mettreAJourStatistiques();
        showAlert("Succès", "✅ Données actualisées", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handleAjouter() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("➕ Ajouter un utilisateur");
        dialog.setHeaderText(null);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: white; -fx-background-color: white;");

        VBox mainContainer = new VBox(20);
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPadding(new Insets(30, 40, 30, 40));
        mainContainer.setStyle("-fx-background-color: white;");
        mainContainer.setPrefWidth(550);

        VBox headerBox = new VBox(12);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setStyle("-fx-background-color: linear-gradient(to right, #CE1126, #8B0000); -fx-padding: 25; -fx-background-radius: 15;");

        Label iconLabel = new Label("➕");
        iconLabel.setStyle("-fx-font-size: 45px;");
        Label titleLabel = new Label("Nouvel utilisateur");
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        headerBox.getChildren().addAll(iconLabel, titleLabel);
        mainContainer.getChildren().add(headerBox);

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(20);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(20, 0, 20, 0));

        String labelStyle = "-fx-text-fill: #CE1126; -fx-font-weight: bold; -fx-font-size: 14px;";
        String fieldStyle = "-fx-background-color: #f8f9fa; -fx-text-fill: #1a1a1a; -fx-font-size: 13px; -fx-padding: 12; -fx-background-radius: 10; -fx-border-color: #CE1126; -fx-border-width: 2; -fx-border-radius: 10;";

        Label lblNom = new Label("Nom complet *");
        lblNom.setStyle(labelStyle);
        TextField txtNom = new TextField();
        txtNom.setStyle(fieldStyle);
        txtNom.setPromptText("Entrez le nom complet");
        grid.add(lblNom, 0, 0);
        grid.add(txtNom, 1, 0);

        Label lblEmail = new Label("Email *");
        lblEmail.setStyle(labelStyle);
        TextField txtEmail = new TextField();
        txtEmail.setStyle(fieldStyle);
        txtEmail.setPromptText("exemple@email.com");
        grid.add(lblEmail, 0, 1);
        grid.add(txtEmail, 1, 1);

        Label lblMotDePasse = new Label("Mot de passe *");
        lblMotDePasse.setStyle(labelStyle);
        PasswordField txtMotDePasse = new PasswordField();
        txtMotDePasse.setStyle(fieldStyle);
        txtMotDePasse.setPromptText("••••••••");
        grid.add(lblMotDePasse, 0, 2);
        grid.add(txtMotDePasse, 1, 2);

        Label lblRegion = new Label("Région");
        lblRegion.setStyle(labelStyle);
        ComboBox<String> cmbRegion = new ComboBox<>();
        cmbRegion.getItems().addAll("Tunis", "Ariana", "Ben Arous", "Manouba", "Nabeul", "Zaghouan", "Bizerte", "Béja", "Jendouba", "Kef", "Siliana", "Kairouan", "Kasserine", "Sidi Bouzid", "Sousse", "Monastir", "Mahdia", "Sfax", "Gafsa", "Tozeur", "Kebili", "Gabès", "Medenine", "Tataouine");
        cmbRegion.setValue("Tunis");
        cmbRegion.setStyle(fieldStyle);
        grid.add(lblRegion, 0, 3);
        grid.add(cmbRegion, 1, 3);

        Label lblDate = new Label("Date de naissance");
        lblDate.setStyle(labelStyle);
        DatePicker datePicker = new DatePicker();
        datePicker.setStyle(fieldStyle);
        grid.add(lblDate, 0, 4);
        grid.add(datePicker, 1, 4);

        Label lblRole = new Label("Rôle *");
        lblRole.setStyle(labelStyle);
        ComboBox<String> cmbRole = new ComboBox<>();
        cmbRole.getItems().addAll("admin", "user");
        cmbRole.setValue("user");
        cmbRole.setStyle(fieldStyle);
        grid.add(lblRole, 0, 5);
        grid.add(cmbRole, 1, 5);

        Label lblPhoto = new Label("Photo de profil");
        lblPhoto.setStyle(labelStyle);
        VBox photoBox = new VBox(10);
        photoBox.setAlignment(Pos.CENTER_LEFT);
        Label photoLabel = new Label("Aucune photo sélectionnée");
        photoLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 12px;");

        final File[] selectedFile = {null};
        Button btnPhoto = new Button("📷 Choisir");
        btnPhoto.setStyle("-fx-background-color: linear-gradient(to right, #CE1126, #8B0000); -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 10 20; -fx-background-radius: 10; -fx-cursor: hand;");

        btnPhoto.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Choisir une photo");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            File file = fileChooser.showOpenDialog(dialog.getOwner());
            if (file != null) {
                selectedFile[0] = file;
                photoLabel.setText("✅ " + file.getName());
                photoLabel.setStyle("-fx-text-fill: #28a745; -fx-font-size: 12px; -fx-font-weight: bold;");
            }
        });

        photoBox.getChildren().addAll(btnPhoto, photoLabel);
        grid.add(lblPhoto, 0, 6);
        grid.add(photoBox, 1, 6);

        mainContainer.getChildren().add(grid);
        scrollPane.setContent(mainContainer);
        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setStyle("-fx-background-color: white; -fx-background-radius: 20;");
        dialog.getDialogPane().setPrefSize(600, 700);

        ButtonType saveButtonType = new ButtonType("✅ Ajouter", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("✖ Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        dialog.setOnShowing(e -> {
            Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);
            Button cancelButton = (Button) dialog.getDialogPane().lookupButton(cancelButtonType);

            if (saveButton != null) {
                saveButton.setStyle("-fx-background-color: linear-gradient(to right, #CE1126, #8B0000); -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 12 35; -fx-background-radius: 20; -fx-cursor: hand;");
            }

            if (cancelButton != null) {
                cancelButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #666; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 12 35; -fx-background-radius: 20; -fx-border-color: #CE1126; -fx-border-width: 2; -fx-border-radius: 20; -fx-cursor: hand;");
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == saveButtonType) {
            String nom = txtNom.getText().trim();
            String email = txtEmail.getText().trim();
            String motDePasse = txtMotDePasse.getText();
            String region = cmbRegion.getValue();
            LocalDate dateNaissance = datePicker.getValue();
            String role = cmbRole.getValue();

            if (nom.isEmpty() || email.isEmpty() || motDePasse.isEmpty()) {
                showAlert("Erreur", "❌ Veuillez remplir tous les champs obligatoires", Alert.AlertType.ERROR);
                return;
            }

            if (!EMAIL_PATTERN.matcher(email).matches()) {
                showAlert("Erreur", "❌ Format d'email invalide", Alert.AlertType.ERROR);
                return;
            }

            if (motDePasse.length() < 6) {
                showAlert("Erreur", "❌ Le mot de passe doit contenir au moins 6 caractères", Alert.AlertType.ERROR);
                return;
            }

            String photoPath = null;
            if (selectedFile[0] != null) {
                try {
                    String uploadDir = "uploads/profiles/";
                    File uploadDirFile = new File(uploadDir);
                    if (!uploadDirFile.exists()) uploadDirFile.mkdirs();

                    String fileName = "profile_" + System.currentTimeMillis() + selectedFile[0].getName().substring(selectedFile[0].getName().lastIndexOf("."));
                    Path destination = Paths.get(uploadDir + fileName);
                    Files.copy(selectedFile[0].toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
                    photoPath = destination.toString();
                } catch (IOException ex) {
                    System.err.println("❌ Erreur sauvegarde photo: " + ex.getMessage());
                }
            }

            int pointsInscription = 50;

            try (Connection conn = DBConnection.getConnection()) {
                // 1️⃣ Insert utilisateur
                String query = "INSERT INTO utilisateur (nom, email, motDePasse, dateNaissance, region, role, photo) VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pst = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
                    pst.setString(1, nom);
                    pst.setString(2, email);
                    pst.setString(3, motDePasse);
                    pst.setObject(4, dateNaissance);
                    pst.setString(5, region);
                    pst.setString(6, role);
                    pst.setString(7, photoPath);

                    int rowsAffected = pst.executeUpdate();
                    if (rowsAffected > 0) {
                        ResultSet generatedKeys = pst.getGeneratedKeys();
                        if (generatedKeys.next()) {
                            int newUserId = generatedKeys.getInt(1);

                            // 2️⃣ Ajouter les points d’inscription
                            String insertPoints = "INSERT INTO PointsSolde (idUtilisateur, solde) VALUES (?, ?)";
                            try (PreparedStatement pstPoints = conn.prepareStatement(insertPoints)) {
                                pstPoints.setInt(1, newUserId);
                                pstPoints.setInt(2, pointsInscription);
                                pstPoints.executeUpdate();
                            }
                        }
                    }
                }

                // 3️⃣ Recharger les utilisateurs pour le TableView
                chargerUtilisateurs();
                mettreAJourStatistiques();
            } catch (Exception ex) {
                System.err.println("❌ Erreur ajout: " + ex.getMessage());
                showAlert("Erreur", "❌ Erreur lors de l'ajout", Alert.AlertType.ERROR);
            }
        }
    }

    private void handleModifier(Utilisateur user) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("✏️ Modifier l'utilisateur");
        dialog.setHeaderText(null);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: white; -fx-background-color: white;");

        VBox mainContainer = new VBox(20);
        mainContainer.setAlignment(Pos.CENTER);
        mainContainer.setPadding(new Insets(30, 40, 30, 40));
        mainContainer.setStyle("-fx-background-color: white;");
        mainContainer.setPrefWidth(550);

        VBox headerBox = new VBox(12);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setStyle("-fx-background-color: linear-gradient(to right, #ffc107, #ff9800); -fx-padding: 25; -fx-background-radius: 15;");

        Label iconLabel = new Label("✏️");
        iconLabel.setStyle("-fx-font-size: 45px;");
        Label titleLabel = new Label("Modifier l'utilisateur");
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        headerBox.getChildren().addAll(iconLabel, titleLabel);
        mainContainer.getChildren().add(headerBox);

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(20);
        grid.setAlignment(Pos.CENTER);
        grid.setPadding(new Insets(20, 0, 20, 0));

        String labelStyle = "-fx-text-fill: #ffc107; -fx-font-weight: bold; -fx-font-size: 14px;";
        String fieldStyle = "-fx-background-color: #f8f9fa; -fx-text-fill: #1a1a1a; -fx-font-size: 13px; -fx-padding: 12; -fx-background-radius: 10; -fx-border-color: #ffc107; -fx-border-width: 2; -fx-border-radius: 10;";

        Label lblNom = new Label("Nom complet *");
        lblNom.setStyle(labelStyle);
        TextField txtNom = new TextField(user.getNom());
        txtNom.setStyle(fieldStyle);
        grid.add(lblNom, 0, 0);
        grid.add(txtNom, 1, 0);

        Label lblEmail = new Label("Email *");
        lblEmail.setStyle(labelStyle);
        TextField txtEmail = new TextField(user.getEmail());
        txtEmail.setStyle(fieldStyle);
        grid.add(lblEmail, 0, 1);
        grid.add(txtEmail, 1, 1);

        Label lblRegion = new Label("Région");
        lblRegion.setStyle(labelStyle);
        ComboBox<String> cmbRegion = new ComboBox<>();
        cmbRegion.getItems().addAll("Tunis", "Ariana", "Ben Arous", "Manouba", "Nabeul", "Zaghouan", "Bizerte", "Béja", "Jendouba", "Kef", "Siliana", "Kairouan", "Kasserine", "Sidi Bouzid", "Sousse", "Monastir", "Mahdia", "Sfax", "Gafsa", "Tozeur", "Kebili", "Gabès", "Medenine", "Tataouine");
        cmbRegion.setValue(user.getRegion() != null ? user.getRegion() : "Tunis");
        cmbRegion.setStyle(fieldStyle);
        grid.add(lblRegion, 0, 2);
        grid.add(cmbRegion, 1, 2);

        Label lblDate = new Label("Date de naissance");
        lblDate.setStyle(labelStyle);
        DatePicker datePicker = new DatePicker();
        if (user.getDateNaissance() != null) {
            datePicker.setValue(user.getDateNaissance());
        }
        datePicker.setStyle(fieldStyle);
        grid.add(lblDate, 0, 3);
        grid.add(datePicker, 1, 3);

        Label lblRole = new Label("Rôle *");
        lblRole.setStyle(labelStyle);
        ComboBox<String> cmbRole = new ComboBox<>();
        cmbRole.getItems().addAll("admin", "user");
        cmbRole.setValue(user.getRole());
        cmbRole.setStyle(fieldStyle);
        grid.add(lblRole, 0, 4);
        grid.add(cmbRole, 1, 4);

        mainContainer.getChildren().add(grid);
        scrollPane.setContent(mainContainer);
        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setStyle("-fx-background-color: white; -fx-background-radius: 20;");
        dialog.getDialogPane().setPrefSize(600, 600);

        ButtonType saveButtonType = new ButtonType("✅ Enregistrer", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType("✖ Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, cancelButtonType);

        dialog.setOnShowing(e -> {
            Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);
            Button cancelButton = (Button) dialog.getDialogPane().lookupButton(cancelButtonType);

            if (saveButton != null) {
                saveButton.setStyle("-fx-background-color: linear-gradient(to right, #ffc107, #ff9800); -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 12 35; -fx-background-radius: 20; -fx-cursor: hand;");
            }

            if (cancelButton != null) {
                cancelButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #666; -fx-font-weight: bold; -fx-font-size: 14px; -fx-padding: 12 35; -fx-background-radius: 20; -fx-border-color: #ffc107; -fx-border-width: 2; -fx-border-radius: 20; -fx-cursor: hand;");
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();

        if (result.isPresent() && result.get() == saveButtonType) {
            String nom = txtNom.getText().trim();
            String email = txtEmail.getText().trim();
            String region = cmbRegion.getValue();
            LocalDate dateNaissance = datePicker.getValue();
            String role = cmbRole.getValue();

            if (nom.isEmpty() || email.isEmpty()) {
                showAlert("Erreur", "❌ Le nom et l'email sont obligatoires", Alert.AlertType.ERROR);
                return;
            }

            if (!EMAIL_PATTERN.matcher(email).matches()) {
                showAlert("Erreur", "❌ Format d'email invalide", Alert.AlertType.ERROR);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                String query = "UPDATE utilisateur SET nom = ?, email = ?, region = ?, dateNaissance = ?, role = ? WHERE idUtilisateur = ?";
                try (PreparedStatement pst = conn.prepareStatement(query)) {
                    pst.setString(1, nom);
                    pst.setString(2, email);
                    pst.setString(3, region);
                    pst.setObject(4, dateNaissance);
                    pst.setString(5, role);
                    pst.setInt(6, user.getIdUtilisateur());

                    int rowsAffected = pst.executeUpdate();

                    if (rowsAffected > 0) {
                        showAlert("Succès", "✅ Utilisateur modifié avec succès !", Alert.AlertType.INFORMATION);
                        chargerUtilisateurs();
                        mettreAJourStatistiques();
                    }
                }
            } catch (Exception ex) {
                System.err.println("❌ Erreur modification: " + ex.getMessage());
                showAlert("Erreur", "❌ Erreur lors de la modification", Alert.AlertType.ERROR);
            }
        }
    }

    private void handleSupprimer(Utilisateur user) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("⚠️ Confirmer la suppression");
        alert.setHeaderText("Êtes-vous sûr de vouloir supprimer cet utilisateur ?");
        alert.setContentText("Utilisateur: " + user.getNom() + "\nEmail: " + user.getEmail());

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try (Connection conn = DBConnection.getConnection()) {
                String query = "DELETE FROM utilisateur WHERE idUtilisateur = ?";
                try (PreparedStatement pst = conn.prepareStatement(query)) {
                    pst.setInt(1, user.getIdUtilisateur());
                    int rowsAffected = pst.executeUpdate();

                    if (rowsAffected > 0) {
                        showAlert("Succès", "✅ Utilisateur supprimé avec succès !", Alert.AlertType.INFORMATION);
                        chargerUtilisateurs();
                        mettreAJourStatistiques();
                    }
                }
            } catch (Exception e) {
                System.err.println("❌ Erreur suppression: " + e.getMessage());
                showAlert("Erreur", "❌ Erreur lors de la suppression", Alert.AlertType.ERROR);
            }
        }
    }

    @FXML
    public void handleShowProfile(MouseEvent event) {
        handleShowProfilePopup();
    }

    @FXML
    public void handleShowProfilePopup() {
        if (utilisateurConnecte != null) {
            if (lblPopupNom != null) lblPopupNom.setText(utilisateurConnecte.getNom());
            if (lblPopupEmail != null) lblPopupEmail.setText(utilisateurConnecte.getEmail());
            if (lblPopupRole != null) lblPopupRole.setText("👑 " + (utilisateurConnecte.getRole() != null ? utilisateurConnecte.getRole().substring(0, 1).toUpperCase() + utilisateurConnecte.getRole().substring(1) : "Admin"));
            if (lblPopupId != null) lblPopupId.setText(String.valueOf(utilisateurConnecte.getIdUtilisateur()));

            if (utilisateurConnecte.getDateNaissance() != null && lblPopupDateNaissance != null) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                lblPopupDateNaissance.setText(utilisateurConnecte.getDateNaissance().format(formatter));
            }

            if (lblPopupRegion != null) {
                lblPopupRegion.setText(utilisateurConnecte.getRegion() != null ? utilisateurConnecte.getRegion() : "Non spécifié");
            }

            String initiales = obtenirInitiales(utilisateurConnecte.getNom());
            if (lblPopupInitials != null) lblPopupInitials.setText(initiales);

            String photoPath = utilisateurConnecte.getPhoto();
            if (photoPath != null && !photoPath.isEmpty()) {
                try {
                    File photoFile = new File(photoPath);
                    if (photoFile.exists()) {
                        Image profileImage = new Image(photoFile.toURI().toString());
                        if (popupProfileCircle != null) {
                            popupProfileCircle.setFill(new ImagePattern(profileImage));
                            if (lblPopupInitials != null) lblPopupInitials.setVisible(false);
                        }
                    }
                } catch (Exception e) {
                    System.err.println("❌ Erreur chargement photo popup: " + e.getMessage());
                }
            }
        }

        if (overlayPane != null) overlayPane.setVisible(true);
    }

    @FXML
    public void handleCloseProfilePopup() {
        if (overlayPane != null) overlayPane.setVisible(false);
    }

    @FXML
    public void consumeEvent(MouseEvent event) {
        event.consume();
    }

    @FXML
    public void handleModifierProfilFromPopup() {
        if (utilisateurConnecte != null) {
            handleModifier(utilisateurConnecte);
        }
    }

    @FXML
    public void handleDeconnexionFromPopup() {
        handleDeconnexion();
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
                System.out.println("✅ Déconnexion admin");
            } catch (IOException e) {
                System.err.println("❌ Erreur déconnexion: " + e.getMessage());
            }
        }
    }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.setStyle("-fx-background-color: white; -fx-border-color: #CE1126; -fx-border-width: 2; -fx-border-radius: 15;");
        alert.showAndWait();
    }
}