package org.example.agentapp.gui;

import org.example.agentapp.MainApp;
import org.example.agentapp.logic.Helper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import jade.wrapper.AgentController;
import org.example.agentapp.logic.commands.*;
import org.example.agentapp.logic.agents.AgentType;

import java.util.*;

public class AgentGUI extends Application {
    private final ListView<String> containerList = new ListView<>();
    private final ListView<String> agentList = new ListView<>();
    private final Map<String, Stage> agentFrames = new HashMap<>();
    private AgentController managerAgent;

    @Override
    public void start(Stage stage) {

        // set up the container section
        containerList.getItems().addAll(Helper.getAllContainerNames());
        containerList.getSelectionModel().selectFirst();
        containerList.setPrefHeight(150);
        containerList.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #bdc3c7; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 5; " +
            "-fx-background-radius: 5;"
        );

        Label containerLabel = new Label("📦 Containers");
        containerLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Button btnCreateContainer = new Button("➕ Create");
        Button btnDeleteContainer = new Button("🗑 Delete");
        styleButton(btnCreateContainer, "#27ae60", "#229954");
        styleButton(btnDeleteContainer, "#e74c3c", "#c0392b");
        btnCreateContainer.setOnAction(e -> onCreateContainer());
        btnDeleteContainer.setOnAction(e -> onDeleteContainer());
        HBox containerControls = new HBox(10, btnCreateContainer, btnDeleteContainer);
        containerControls.setAlignment(javafx.geometry.Pos.CENTER);

        // set up the agent section
        Label agentLabel = new Label("🤖 Agents");
        agentLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        agentList.setPrefHeight(150);
        agentList.setStyle(
            "-fx-background-color: white; " +
            "-fx-border-color: #bdc3c7; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 5; " +
            "-fx-background-radius: 5;"
        );

        Button btnCreate = new Button("➕ Create");
        Button btnDelete = new Button("🗑 Delete");
        Button btnMove = new Button("↔ Move");

        styleButton(btnCreate, "#3498db", "#2980b9");
        styleButton(btnDelete, "#e74c3c", "#c0392b");
        styleButton(btnMove, "#f39c12", "#d68910");

        btnCreate.setOnAction(e -> onCreate());
        btnDelete.setOnAction(e -> onDelete());
        btnMove.setOnAction(e -> onMove());

        HBox controls = new HBox(10, btnCreate, btnDelete, btnMove);
        controls.setAlignment(javafx.geometry.Pos.CENTER);

        VBox root = new VBox(15, containerLabel, containerList, containerControls,
                agentLabel, agentList, controls);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #ecf0f1;");

        Scene scene = new Scene(root, 430, 520);
        stage.setScene(scene);
        stage.setTitle("JADE Agent Manager");
        stage.show();

        // register notification callback for alerts from agents
        Helper.setNotificationCallback(msg ->
            Platform.runLater(() -> showAlert(msg))
        );

        // try to get controller for manager (may not be immediately available)
        try {
            managerAgent = MainApp.mainContainer.getAgent(MainApp.managerAgentName);
        } catch (Exception ignored) {
        }

        // do initial refresh
        Platform.runLater(this::refreshAgentsAndFrames);
    }

    private void refreshContainers() {
        Platform.runLater(() -> containerList.getItems().setAll(Helper.getAllContainerNames()));
    }

    private void sendCommand(AgentCommand cmd) {
        try {
            if (managerAgent == null) managerAgent = MainApp.mainContainer.getAgent(MainApp.managerAgentName);
            managerAgent.putO2AObject(cmd, false);
        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert("Failed to send command: " + ex.getMessage());
        }
    }

    private void openAgentFrame(String agentName) {
        // manager agent has no UI frame, only logic
        if (agentName.equals(MainApp.managerAgentName)) {
            return;
        }
        
        AgentType agentType = Helper.getAgentType(agentName);
        if (agentType == AgentType.CONSUMER) {
            openConsumerFrame(agentName);
        } else {
            openWorkerFrame(agentName);
        }
    }

    private void openWorkerFrame(String agentName) {
        Stage s = new Stage();
        AgentType agentType = Helper.getAgentType(agentName);
        
        String icon = "🤖";
        if (agentType == AgentType.PROVIDER) {
            icon = "🔧";
        }
//        else if (agentType == AgentType.CONSUMER) {
//            icon = "📡";
//        }
        
        s.setTitle(icon + " Agent: " + agentName);

        Label lbl = new Label(icon + " Agent: " + agentName);
        lbl.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label typeLabel = new Label("Type: " + agentType);
        typeLabel.setStyle("-fx-text-fill: #2c3e50; -fx-font-size: 12px;");

        Label location = new Label(getAgentLocation(agentName));
        location.setStyle("-fx-text-fill: #7f8c8d; -fx-font-style: italic;");

        Button btnDelete = new Button("🗑 Delete Me");
        Button btnSend = new Button("✉ Send Message");
        Button btnBroadcast = new Button("📢 Broadcast");
        Button btnClear = new Button("🧹 Clear");

        styleButton(btnSend, "#3498db", "#2980b9");
        styleButton(btnBroadcast, "#9b59b6", "#8e44ad");
        styleButton(btnDelete, "#e74c3c", "#c0392b");
        styleButton(btnClear, "#95a5a6", "#7f8c8d");

        TextFlow messagesFlow = new TextFlow();
        messagesFlow.setStyle("-fx-background-color: #ffffff;");

        ScrollPane messagesArea = new ScrollPane(messagesFlow);
        messagesArea.setFitToWidth(true);
        messagesArea.setPrefHeight(200);
        messagesArea.setStyle(
            "-fx-background: #ffffff; " +
            "-fx-border-color: #bdc3c7; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 5; " +
            "-fx-background-radius: 5;"
        );

        btnDelete.setOnAction(e -> {
            String containerName = Helper.getContainerOfAgent(agentName);
            DeleteCommand c = new DeleteCommand(agentName, containerName);
            sendCommand(c);
            closeAgentFrame(agentName);
            Platform.runLater(() -> {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ignored) {
                }
                refreshAgentsAndFrames();
            });
        });

        btnSend.setOnAction(e -> onSendMessage(agentName));
        btnBroadcast.setOnAction(e -> onBroadcast(agentName));
        btnClear.setOnAction(e -> messagesFlow.getChildren().clear());

        HBox buttons = new HBox(10, btnSend, btnBroadcast, btnDelete, btnClear);
        buttons.setAlignment(javafx.geometry.Pos.CENTER);
        buttons.setPadding(new Insets(5, 0, 0, 0));

        Label locationLabel = new Label("📍 Location:");
        locationLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");
        HBox loc = new HBox(8, locationLabel, location);
        loc.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label messagesLabel = new Label("💬 Messages:");
        messagesLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");

        VBox v = new VBox(12, lbl, typeLabel, loc, messagesLabel, messagesArea, buttons);
        v.setPadding(new Insets(15));
        v.setStyle("-fx-background-color: #ecf0f1;");

        s.setScene(new Scene(v, 400, 350));
        s.show();
        agentFrames.put(agentName, s);

        Helper.registerMessageListener(agentName, msg -> Platform.runLater(() -> {
            // extract sender name from message format "from <sender>: <content>"
            String senderName = extractSenderName(msg);
            String color = Helper.getAgentColor(senderName);

            Text text = new Text(msg + System.lineSeparator());
            text.setStyle("-fx-font-family: 'Consolas', 'Monaco', monospace; -fx-font-size: 11px; -fx-fill: " + color + ";");
            messagesFlow.getChildren().add(text);

            // auto-scroll to bottom
            messagesArea.setVvalue(1.0);
        }));

        // periodic location update
        final Timer t = new Timer(true);
        t.scheduleAtFixedRate(new TimerTask() {
            public void run() {
                Platform.runLater(() -> {
//                    if (!s.isShowing()) {
//                        t.cancel();
//                        agentFrames.remove(agentName);
//                        return;
//                    }
                    location.setText(getAgentLocation(agentName));
                });
            }
        }, 1000, 1500);

        s.setOnCloseRequest(ev -> {
            Helper.unregisterMessageListener(agentName);
            t.cancel();
            agentFrames.remove(agentName);
        });
    }

    private void openConsumerFrame(String agentName) {
        Stage s = new Stage();
        s.setTitle("📡 Consumer Agent: " + agentName);

        Label lbl = new Label("📡 Consumer Agent: " + agentName);
        lbl.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label typeLabel = new Label("Type: CONSUMER");
        typeLabel.setStyle("-fx-text-fill: #2c3e50; -fx-font-size: 12px;");

        Label location = new Label(getAgentLocation(agentName));
        location.setStyle("-fx-text-fill: #7f8c8d; -fx-font-style: italic;");

        // service request buttons
        Label serviceLabel = new Label("🔧 Request Services:");
        serviceLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e; -fx-font-size: 13px;");
        
        Button btnAskTime = new Button("⏰ Ask Time");
        Button btnAskBirthday = new Button("🎂 Ask Happy Birthday");
        Button btnAskAddition = new Button("➕ Ask Addition");
        
        styleButton(btnAskTime, "#16a085", "#138d75");
        styleButton(btnAskBirthday, "#e91e63", "#c2185b");
        styleButton(btnAskAddition, "#ff9800", "#f57c00");

        btnAskTime.setOnAction(e -> requestService(agentName, "give-time", null));
        btnAskBirthday.setOnAction(e -> requestService(agentName, "sing-happy-birthday", null));
        btnAskAddition.setOnAction(e -> {
            // prompt for two numbers
            TextInputDialog dlg = new TextInputDialog("5 3");
            dlg.setHeaderText("Enter two integers separated by space (e.g., 5 3):");
            Optional<String> result = dlg.showAndWait();
            result.ifPresent(numbers -> requestService(agentName, "addition", numbers));
        });

        HBox serviceButtons = new HBox(8, btnAskTime, btnAskBirthday, btnAskAddition);
        serviceButtons.setAlignment(javafx.geometry.Pos.CENTER);

        // regular agent buttons
        Button btnDelete = new Button("🗑 Delete Me");
        Button btnSend = new Button("✉ Send Message");
        Button btnBroadcast = new Button("📢 Broadcast");
        Button btnClear = new Button("🧹 Clear");

        styleButton(btnSend, "#3498db", "#2980b9");
        styleButton(btnBroadcast, "#9b59b6", "#8e44ad");
        styleButton(btnDelete, "#e74c3c", "#c0392b");
        styleButton(btnClear, "#95a5a6", "#7f8c8d");

        TextFlow messagesFlow = new TextFlow();
        messagesFlow.setStyle("-fx-background-color: #ffffff;");

        ScrollPane messagesArea = new ScrollPane(messagesFlow);
        messagesArea.setFitToWidth(true);
        messagesArea.setPrefHeight(200);
        messagesArea.setStyle(
            "-fx-background: #ffffff; " +
            "-fx-border-color: #bdc3c7; " +
            "-fx-border-width: 1; " +
            "-fx-border-radius: 5; " +
            "-fx-background-radius: 5;"
        );

        btnDelete.setOnAction(e -> {
            String containerName = Helper.getContainerOfAgent(agentName);
            DeleteCommand c = new DeleteCommand(agentName, containerName);
            sendCommand(c);
            closeAgentFrame(agentName);
            Platform.runLater(() -> {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ignored) {
                }
                refreshAgentsAndFrames();
            });
        });

        btnSend.setOnAction(e -> onSendMessage(agentName));
        btnBroadcast.setOnAction(e -> onBroadcast(agentName));
        btnClear.setOnAction(e -> messagesFlow.getChildren().clear());

        HBox buttons = new HBox(10, btnSend, btnBroadcast, btnDelete, btnClear);
        buttons.setAlignment(javafx.geometry.Pos.CENTER);
        buttons.setPadding(new Insets(5, 0, 0, 0));

        Label locationLabel = new Label("📍 Location:");
        locationLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");
        HBox loc = new HBox(8, locationLabel, location);
        loc.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label messagesLabel = new Label("💬 Messages:");
        messagesLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #34495e;");

        VBox v = new VBox(12, lbl, typeLabel, loc, serviceLabel, serviceButtons, messagesLabel, messagesArea, buttons);
        v.setPadding(new Insets(15));
        v.setStyle("-fx-background-color: #ecf0f1;");

        s.setScene(new Scene(v, 450, 420));
        s.show();
        agentFrames.put(agentName, s);

        Helper.registerMessageListener(agentName, msg -> Platform.runLater(() -> {
            // extract sender name from message format "from <sender>: <content>"
            String senderName = extractSenderName(msg);
            String color = Helper.getAgentColor(senderName);

            Text text = new Text(msg + System.lineSeparator());
            text.setStyle("-fx-font-family: 'Consolas', 'Monaco', monospace; -fx-font-size: 11px; -fx-fill: " + color + ";");
            messagesFlow.getChildren().add(text);

            // auto-scroll to bottom
            messagesArea.setVvalue(1.0);
        }));

        final Timer t = new Timer(true);
        t.scheduleAtFixedRate(new TimerTask() {
            public void run() {
                Platform.runLater(() -> {
                    if (!s.isShowing()) {
                        t.cancel();
                        agentFrames.remove(agentName);
                        return;
                    }
                    location.setText(getAgentLocation(agentName));
                });
            }
        }, 1000, 1500);

        s.setOnCloseRequest(ev -> {
            Helper.unregisterMessageListener(agentName);
            t.cancel();
            agentFrames.remove(agentName);
        });
    }

    private void requestService(String consumerAgentName, String serviceType, String data) {
        try {
            AgentController consumer = Helper.getContainer(Helper.getContainerOfAgent(consumerAgentName))
                    .getAgent(consumerAgentName);
            
            // import the inner class
            org.example.agentapp.logic.agents.ConsumerAgent.ServiceRequest req = 
                new org.example.agentapp.logic.agents.ConsumerAgent.ServiceRequest(serviceType, data);
            
            consumer.putO2AObject(req, false);
        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert("Failed to send service request: " + ex.getMessage());
        }
    }

    private String extractSenderName(String message) {
        // expected format: "from <sender>: <content>"
        if (message != null && message.startsWith("From ")) {
            int colonIndex = message.indexOf(':');
            if (colonIndex > 5) {
                return message.substring(5, colonIndex).trim();
            }
        }
        return "unknown";
    }

    private void closeAgentFrame(String agentName) {
        Stage s = agentFrames.remove(agentName);
        if (s != null) Platform.runLater(s::close);
    }

    private String getAgentLocation(String agentName) {
        String c = Helper.getContainerOfAgent(agentName);
        return c != null ? c : "not present";
    }

    private void showAlert(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.showAndWait();
    }

    private void styleButton(Button btn, String baseColor, String hoverColor) {
        btn.setStyle(String.format(
            "-fx-background-color: %s; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 8 15 8 15; " +
            "-fx-background-radius: 5; " +
            "-fx-cursor: hand;", baseColor));
        btn.setOnMouseEntered(e -> btn.setStyle(String.format(
            "-fx-background-color: %s; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 8 15 8 15; " +
            "-fx-background-radius: 5; " +
            "-fx-cursor: hand;", hoverColor)));
        btn.setOnMouseExited(e -> btn.setStyle(String.format(
            "-fx-background-color: %s; " +
            "-fx-text-fill: white; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 8 15 8 15; " +
            "-fx-background-radius: 5; " +
            "-fx-cursor: hand;", baseColor)));
    }

    private void refreshAgentsAndFrames() {

        containerList.getItems().setAll(Helper.getAllContainerNames());

        // use helper registry instead of calling container internals
        List<String> agents = Helper.getAllAgents();
        Collections.sort(agents);
        
        // format agent names with tags based on type
        List<String> displayNames = new ArrayList<>();
        for (String agent : agents) {
            AgentType type = Helper.getAgentType(agent);
            String displayName = agent;
            if (type == AgentType.PROVIDER) {
                displayName = agent + " [SP]";
            } else if (type == AgentType.CONSUMER) {
                displayName = agent + " [C]";
            }
            displayNames.add(displayName);
        }
        
        agentList.getItems().setAll(displayNames);

        // open frames for any agent that doesn't have one
        for (String a : agents) {
            if (!agentFrames.containsKey(a)) openAgentFrame(a);
        }

        // close frames for agents no longer present
        var toClose = agentFrames.keySet().stream().filter(k -> !agents.contains(k)).toList();
        toClose.forEach(this::closeAgentFrame);
    }

    // button handlers
    private void onCreate() {
        // step 1: get agent name
        TextInputDialog nameDialog = new TextInputDialog("agent");
        nameDialog.setHeaderText("Enter Agent Name:");
        Optional<String> nameResult = nameDialog.showAndWait();

        if (nameResult.isEmpty()) return;
        String agentName = nameResult.get().trim().toLowerCase();

        if (agentName.isEmpty()) {
            showAlert("Agent name cannot be empty.");
            return;
        }

        // step 2: select agent type and services
        Dialog<Map<String, Object>> typeDialog = new Dialog<>();
        typeDialog.setTitle("Select Agent Type");
        typeDialog.setHeaderText("Choose the type of agent to create:");

        CheckBox consumerCheckBox = new CheckBox("Consumer Agent");
        Label separatorLabel = new Label("─── OR ───");
        separatorLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-style: italic;");
        
        Label serviceProviderLabel = new Label("Service Provider with services:");
        serviceProviderLabel.setStyle("-fx-font-weight: bold;");
        
        CheckBox timeServiceCheckBox = new CheckBox("Provide Time Service");
        CheckBox birthdayServiceCheckBox = new CheckBox("Provide Happy Birthday Service");
        CheckBox additionServiceCheckBox = new CheckBox("Provide Addition Service");

        // ensure consumer and provider options are mutually exclusive
        consumerCheckBox.setOnAction(e -> {
            if (consumerCheckBox.isSelected()) {
                timeServiceCheckBox.setSelected(false);
                birthdayServiceCheckBox.setSelected(false);
                additionServiceCheckBox.setSelected(false);
            }
        });
        
        javafx.event.EventHandler<javafx.event.ActionEvent> serviceHandler = e -> {
            if (timeServiceCheckBox.isSelected() || birthdayServiceCheckBox.isSelected() || additionServiceCheckBox.isSelected()) {
                consumerCheckBox.setSelected(false);
            }
        };
        
        timeServiceCheckBox.setOnAction(serviceHandler);
        birthdayServiceCheckBox.setOnAction(serviceHandler);
        additionServiceCheckBox.setOnAction(serviceHandler);

        VBox typeBox = new VBox(10, 
            consumerCheckBox, 
            separatorLabel,
            serviceProviderLabel,
            timeServiceCheckBox, 
            birthdayServiceCheckBox, 
            additionServiceCheckBox);
        typeBox.setPadding(new Insets(10));
        typeDialog.getDialogPane().setContent(typeBox);

        ButtonType okButton = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        typeDialog.getDialogPane().getButtonTypes().addAll(okButton, cancelButton);

        typeDialog.setResultConverter(dialogButton -> {
            if (dialogButton == okButton) {
                Map<String, Object> result = new HashMap<>();
                List<String> services = new ArrayList<>();
                
                if (timeServiceCheckBox.isSelected()) {
                    services.add("give-time");
                }
                if (birthdayServiceCheckBox.isSelected()) {
                    services.add("sing-happy-birthday");
                }
                if (additionServiceCheckBox.isSelected()) {
                    services.add("addition");
                }
                
                AgentType agentType;
                if (consumerCheckBox.isSelected()) {
                    agentType = AgentType.CONSUMER;
                } else if (!services.isEmpty()) {
                    agentType = AgentType.PROVIDER;
                } else {
                    agentType = AgentType.REGULAR; // default WorkerAgent
                }
                
                result.put("agentType", agentType);
                result.put("services", services);
                return result;
            }
            return null;
        });

        Optional<Map<String, Object>> typeResult = typeDialog.showAndWait();
        if (typeResult.isEmpty()) return;
        
        Map<String, Object> result = typeResult.get();
        AgentType agentType = (AgentType) result.get("agentType");
        @SuppressWarnings("unchecked")
        List<String> services = (List<String>) result.get("services");

        // step 3: select container
        List<String> containerNames = Helper.getAllContainerNames();
        if (containerNames.isEmpty()) {
            showAlert("No containers available. Please create one first.");
            return;
        }

        ChoiceDialog<String> containerDialog = new ChoiceDialog<>(containerNames.getFirst(), containerNames);
        containerDialog.setHeaderText("Choose a container for the agent:");
        Optional<String> containerResult = containerDialog.showAndWait();

        if (containerResult.isEmpty()) return;
        String containerName = containerResult.get();

        // step 4: create the agent
        CreateCommand cmd = new CreateCommand(agentName, containerName);
        cmd.setAgentType(agentType);
        cmd.setServices(services);
        sendCommand(cmd);

        // step 5: small delay then refresh (increased to avoid race condition with tickerbehaviour)
        Platform.runLater(() -> {
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {
            }
            refreshAgentsAndFrames();
        });
    }

    private void onDelete() {
        String selected = agentList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Select an agent first.");
            return;
        }
        // remove tags from displayed name
        String agentName = selected.replaceAll(" \\[.*\\]$", "");
        
        if (Objects.equals(agentName, MainApp.managerAgentName)) {
            showAlert("Cannot delete the manager agent.");
            return;
        }
        String container = Helper.getContainerOfAgent(agentName);
        DeleteCommand c = new DeleteCommand(agentName, container);
        sendCommand(c);
        // close frame immediately if opened
        closeAgentFrame(agentName);
        Platform.runLater(() -> {
            try {
                Thread.sleep(200);
            } catch (InterruptedException ignored) {
            }
            refreshAgentsAndFrames();
        });
    }

    private void onMove() {
        String selected = agentList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Select an agent.");
            return;
        }
        
        // remove tags from displayed name
        String agent = selected.replaceAll(" \\[.*\\]$", "");

        if (Objects.equals(agent, MainApp.managerAgentName)) {
            showAlert("Cannot move the manager agent.");
            return;
        }

        List<String> containerNames = Helper.getAllContainerNames();
        if (containerNames.isEmpty()) {
            showAlert("No containers available. Please create one first.");
            return;
        }

        ChoiceDialog<String> dlg = new ChoiceDialog<>(containerNames.getFirst(), containerNames);
        dlg.setHeaderText("Target container:");
        Optional<String> chosen = dlg.showAndWait();
        chosen.ifPresent(target -> {
            MoveCommand c = new MoveCommand(agent, target);
            sendCommand(c);
            Platform.runLater(() -> {
                try {
                    Thread.sleep(400);
                } catch (InterruptedException ignored) {
                }
                refreshAgentsAndFrames();
            });
        });
    }

    private void onCreateContainer() {
        TextInputDialog dlg = new TextInputDialog("container");
        dlg.setHeaderText("Container name:");
        Optional<String> res = dlg.showAndWait();
        res.ifPresent(name -> {
            CreateContainerCommand c = new CreateContainerCommand(name.toLowerCase());
            sendCommand(c);
        });
        // wait briefly for jade to register container
        new Timer(true).schedule(new TimerTask() {
            @Override
            public void run() {
                Platform.runLater(() -> refreshContainers());
            }
        }, 500); // 0.5-second delay
    }

    private void onDeleteContainer() {
        List<String> containerNames = Helper.getAllContainerNames();
        if (containerNames.isEmpty()) {
            showAlert("No containers available. Please create one first.");
            return;
        }


        ChoiceDialog<String> containerDialog = new ChoiceDialog<>(containerNames.getFirst(), containerNames);
        containerDialog.setHeaderText("Choose a container to delete:");
        Optional<String> containerResult = containerDialog.showAndWait();

        containerResult.ifPresent(name -> {
            if (Objects.equals(name, MainApp.mainContainerName)) {
                showAlert("Cannot delete the main container.");
            } else {
                DeleteContainerCommand c = new DeleteContainerCommand(name);
                sendCommand(c);
                new Timer(true).schedule(new TimerTask() {
                    @Override
                    public void run() {
                        Platform.runLater(() -> refreshContainers());
                    }
                }, 500); // 0.5-second delay
            }
        });
    }

    private void onSendMessage(String agentName) {
        List<String> allAgents = new ArrayList<>(Helper.getAllAgents());
        allAgents.remove(agentName);
        if (allAgents.isEmpty()) {
            showAlert("No other agents available to send to.");
            return;
        }
        ChoiceDialog<String> choice = new ChoiceDialog<>(allAgents.getFirst(), allAgents);
        choice.setHeaderText("Choose recipient agent:");
        Optional<String> chosen = choice.showAndWait();
        chosen.ifPresent(target -> {
            TextInputDialog msgDlg = new TextInputDialog();
            msgDlg.setHeaderText("Enter message to " + target + ":");
            Optional<String> msgRes = msgDlg.showAndWait();
            msgRes.ifPresent(msg -> {
                if (msg.trim().isEmpty()) {
                    showAlert("Message cannot be empty.");
                    return;
                }
                SendMessageCommand sm = new SendMessageCommand(agentName, target, msg);
                sendCommand(sm);
            });
        });
    }

    private void onBroadcast(String agentName) {
        List<String> allAgents = new ArrayList<>(Helper.getAllAgents());
        allAgents.remove(agentName);
        if (allAgents.isEmpty()) {
            showAlert("No agents available to broadcast to.");
            return;
        }
        TextInputDialog msgDlg = new TextInputDialog();
        msgDlg.setHeaderText("Enter broadcast message to all agents:");
        Optional<String> msgRes = msgDlg.showAndWait();
        msgRes.ifPresent(msg -> {
            if (msg.trim().isEmpty()) {
                showAlert("Message cannot be empty.");
                return;
            }
            for (String target : allAgents) {
                SendMessageCommand sm = new SendMessageCommand(agentName, target, msg);
                sendCommand(sm);
            }
        });
    }
}
