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
        // fire up the jade runtime
        Runtime rt = Runtime.instance();

        // set up the main container
        Profile mainProfile = new ProfileImpl();
        mainProfile.setParameter(Profile.GUI, "false"); // disable jade's built-in gui
        mainProfile.setParameter(Profile.CONTAINER_NAME, mainContainerName);
        mainContainer = rt.createMainContainer(mainProfile);

        // register it in the helper
        Helper.registerContainer(mainContainerName, mainContainer);

        // start up the manager agent and gui
        AgentController manager = mainContainer.createNewAgent(managerAgentName,
                ManagerAgent.class.getCanonicalName(), new Object[]{});
        manager.start();
        Helper.registerAgent(mainContainerName, managerAgentName);


        // start the sniffer agent for debugging
//        try {
//            snifferAgent = mainContainer.createNewAgent(
//                    "sniffer",
//                    "jade.tools.sniffer.Sniffer",
//                    new Object[0]
//            );
//            snifferAgent.start();
//
//        } catch (Exception e) {
//            System.err.println("Failed to start sniffer agent: " + e.getMessage());
//            e.printStackTrace();
//        }

        AgentGUI.launch(AgentGUI.class, args);
    }
}
