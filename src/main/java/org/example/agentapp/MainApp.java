package org.example.agentapp;

import org.example.agentapp.logic.Helper;
import org.example.agentapp.logic.agents.ManagerAgent;
import org.example.agentapp.gui.AgentGUI;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

public class MainApp {
    public static ContainerController mainContainer;
    private static AgentController snifferAgent;
    public final static String mainContainerName = "main-container";
    public final static String managerAgentName = "manager";

    public static void main(String[] args) throws Exception {
        // Start JADE
        Runtime rt = Runtime.instance();

        // create main container
        Profile mainProfile = new ProfileImpl();
        mainProfile.setParameter(Profile.GUI, "false"); // JADE built-in GUI
        mainProfile.setParameter(Profile.CONTAINER_NAME, mainContainerName);
        mainContainer = rt.createMainContainer(mainProfile);

        // register
        Helper.registerContainer(mainContainerName, mainContainer);

        // start ManagerAgent and GuiAgent
        AgentController manager = mainContainer.createNewAgent(managerAgentName,
                ManagerAgent.class.getCanonicalName(), new Object[]{});
        manager.start();
        Helper.registerAgent(mainContainerName, managerAgentName);


        // start sniffer agent
        try {
            snifferAgent = mainContainer.createNewAgent(
                    "sniffer",
                    "jade.tools.sniffer.Sniffer",
                    new Object[0]
            );
            snifferAgent.start();

        } catch (Exception e) {
            System.err.println("Failed to start sniffer agent: " + e.getMessage());
            e.printStackTrace();
        }

        AgentGUI.launch(AgentGUI.class, args);
    }


}
