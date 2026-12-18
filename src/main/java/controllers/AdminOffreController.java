package controllers;

import entities.Offre;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import services.OffreService;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.List;
import java.util.ResourceBundle;

public class AdminOffreController implements Initializable {

    // --- Éléments de la Vue Liste (AdminOffreList.fxml) ---
    @FXML private TableView<Offre> tableOffres;
    @FXML private TableColumn<Offre, String> colTitre, colType, colValidation;
    @FXML private TableColumn<Offre, Double> colSalaire;
    @FXML private TableColumn<Offre, Void> colActions;
    @FXML private Label statAttente, statApprouvee, statRefusee;

    // --- Éléments de la Vue Détail (AdminOffreDetail.fxml) ---
    @FXML private Label adminDetailTitle, adminDetailDesc, adminDetailLieu, adminDetailStatus;
    @FXML private javafx.scene.shape.Circle statusDot;

    private final OffreService service = new OffreService();
    private ObservableList<Offre> masterData = FXCollections.observableArrayList();

    // Variable statique pour garder l'offre sélectionnée entre les changements de vue
    private static Offre currentSelectedOffre;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Mode LISTE : si la table est présente
        if (tableOffres != null) {
            setupTable();
            loadData();
        }
        // Mode DÉTAIL : si on est sur la page de détail et qu'une offre est sélectionnée
        else if (adminDetailTitle != null && currentSelectedOffre != null) {
            setupAdminDetailPage();
        }
    }

    private void setupTable() {
        colTitre.setCellValueFactory(new PropertyValueFactory<>("title"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type_contrat"));
        colSalaire.setCellValueFactory(new PropertyValueFactory<>("salaire"));

        // Formatage de la colonne Validation (Couleurs)
        colValidation.setCellValueFactory(new PropertyValueFactory<>("statut_validation"));
        colValidation.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    String color = switch (item.toLowerCase()) {
                        case "en_attente", "en attente" -> "#f39c12"; // Orange
                        case "approuvée" -> "#27ae60";               // Vert
                        case "refusée" -> "#e74c3c";                 // Rouge
                        default -> "#2c3e50";
                    };
                    setText(item.substring(0, 1).toUpperCase() + item.substring(1));
                    setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
                }
            }
        });

        // Colonne Actions (Boutons Détails, Approuver, Refuser)
        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button btnApprove = new Button("✔");
            private final Button btnRefuse = new Button("✖");
            private final Button btnDetails = new Button("👁 Détails");
            private final HBox container = new HBox(8, btnDetails, btnApprove, btnRefuse);

            {
                container.setAlignment(Pos.CENTER);
                btnApprove.setStyle("-fx-background-color: #1a3323; -fx-text-fill: white; -fx-cursor: hand;");
                btnRefuse.setStyle("-fx-background-color: #d63031; -fx-text-fill: white; -fx-cursor: hand;");
                btnDetails.setStyle("-fx-background-color: #f1f2f6; -fx-cursor: hand;");

                btnApprove.setOnAction(e -> updateStatus(getTableView().getItems().get(getIndex()), "approuvée"));
                btnRefuse.setOnAction(e -> updateStatus(getTableView().getItems().get(getIndex()), "refusée"));
                btnDetails.setOnAction(e -> {
                    currentSelectedOffre = getTableView().getItems().get(getIndex());
                    switchView("/Views/Offres/AdminOffreDetail.fxml");
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) setGraphic(null);
                else {
                    Offre o = getTableView().getItems().get(getIndex());
                    String status = o.getStatut_validation().toLowerCase();
                    boolean isPending = status.contains("attente");
                    btnApprove.setVisible(isPending);
                    btnRefuse.setVisible(isPending);
                    setGraphic(container);
                }
            }
        });
    }

    private void loadData() {
        try {
            masterData.setAll(service.afficher());
            tableOffres.setItems(masterData);
            updateStats();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void updateStatus(Offre o, String status) {
        try {
            service.updateValidationStatus(o.getId(), status);
            loadData();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void updateStats() {
        if (statAttente == null) return;
        statAttente.setText(String.valueOf(masterData.stream().filter(o -> o.getStatut_validation().toLowerCase().contains("attente")).count()));
        statApprouvee.setText(String.valueOf(masterData.stream().filter(o -> "approuvée".equalsIgnoreCase(o.getStatut_validation())).count()));
        statRefusee.setText(String.valueOf(masterData.stream().filter(o -> "refusée".equalsIgnoreCase(o.getStatut_validation())).count()));
    }

    private void setupAdminDetailPage() {
        adminDetailTitle.setText(currentSelectedOffre.getTitle());
        adminDetailDesc.setText(currentSelectedOffre.getDescription());
        adminDetailLieu.setText("📍 " + currentSelectedOffre.getLieu());

        String status = currentSelectedOffre.getStatut_validation().toLowerCase();
        String color = status.contains("attente") ? "#f39c12" : (status.equals("approuvée") ? "#27ae60" : "#e74c3c");

        adminDetailStatus.setText(status.toUpperCase());
        adminDetailStatus.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
        if (statusDot != null) statusDot.setStyle("-fx-fill: " + color + ";");
    }

    @FXML
    public void goBackToTable() {
        switchView("/Views/Offres/AdminOffreList.fxml");
    }

    private void switchView(String path) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(path));

            // On récupère la scène depuis n'importe quel élément déjà affiché
            Scene scene = (tableOffres != null) ? tableOffres.getScene() : adminDetailTitle.getScene();

            // RECHERCHE DU CONTENEUR CENTRAL (fx:id="contentArea" dans ton FXML principal)
            StackPane contentArea = (StackPane) scene.lookup("#contentArea");

            if (contentArea != null) {
                // ✅ Affichage DANS la même page
                contentArea.getChildren().setAll(root);
            } else {
                // ⚠️ Sécurité : Si le StackPane n'est pas trouvé, on ouvre une nouvelle fenêtre
                System.out.println("Attention : fx:id='contentArea' non trouvé. Vérifie ton FXML principal.");
                javafx.stage.Stage stage = new javafx.stage.Stage();
                stage.setScene(new Scene(root));
                stage.show();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}