package org.example.agentapp.logic.agents;

import jade.core.Agent;
import jade.core.AID;
import jade.core.ContainerID;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;
import org.example.agentapp.logic.Helper;
import org.example.agentapp.logic.commands.*;


import java.util.List;
import java.util.Objects;

public class ManagerAgent extends Agent {

    @Override
    protected void setup() {
        System.out.println(getLocalName() + " ready.");

        // Enable communication from GUI via O2A
        setEnabledO2ACommunication(true, 0);

        // Behaviour to process incoming commands from GUI
        addBehaviour(new jade.core.behaviours.TickerBehaviour(this, 200) {
            public void onTick() {
                Object obj;
                while ((obj = getO2AObject()) != null) {
                    if (obj instanceof AgentCommand cmd) {
                        handleCommand(cmd);
                    }
                }
            }
        });

        // Behaviour to process incoming ACL messages
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                ACLMessage msg = receive();
                if (msg == null) {
                    block();
                    return;
                }

                String content = msg.getContent();
                String sender = (msg.getSender() != null) ? msg.getSender().getLocalName() : "unknown";

                if (content == null) {
                    System.out.println(getLocalName() + " received empty message from " + sender);
                    return;
                }

                // Handle move requests specially
                if (content.startsWith("MOVE-REQUEST;")) {
                    String[] p = content.split(";", 2);
                    if (p.length >= 2) {
                        String target = p[1];
                        System.out.println(getLocalName() + " moving to " + target);
                        ContainerID cid = new ContainerID(target, null);
                        doMove(cid);
                    }
                    return;
                }
                Helper.notifyMessageReceived(getLocalName(), "From " + sender + ": " + content);
            }
        });
    }

    private void handleCommand(AgentCommand cmd) {
        try {
            switch (cmd) {
                case CreateCommand c -> handleCreateAgent(c.name, c.container);
                case DeleteCommand d -> handleDeleteAgent(d.name, d.container);
                case MoveCommand m -> handleMoveAgent(m.name, m.targetContainer);
                case CreateContainerCommand cc -> handleCreateContainer(cc.name);
                case DeleteContainerCommand dc -> handleDeleteContainer(dc.name);
                case SendMessageCommand mc -> handleSendMessage(mc);
                default -> System.out.println("Manager: Unknown command type " + cmd.getClass().getSimpleName());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleCreateAgent(String name, String container) {
        try {

            // get container controller by name
            ContainerController cc = Helper.getContainer(container);
            if (cc == null) {
                Helper.showNotification("Container not found: " + container);
                return;
            }

            // Prevent duplicate agent creation
            if (Helper.agentExists(name)) {
                Helper.showNotification("Agent '" + name + "' already exists.");
                return;
            }

            String className = WorkerAgent.class.getCanonicalName();
            AgentController ac = cc.createNewAgent(name, className, new Object[]{});
            ac.start();
            Helper.registerAgent(container, name);

            System.out.println("Created agent '" + name + "' in " + container);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleDeleteAgent(String name, String container) {
        try {

            if (Objects.equals(name, "manager")) {
                Helper.showNotification("Cannot delete the manager agent.");
                return;
            }
            ContainerController cc = Helper.getContainer(container);
            if (cc == null) return;
            try {
                AgentController ac = cc.getAgent(name);
                if (ac != null) {
                    ac.kill();
                    Helper.unregisterAgent(name);
                    System.out.println("Deleted agent '" + name + "'");
                    return;
                }
            } catch (Exception ignored) {}
            Helper.showNotification("Agent not found: " + name);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleMoveAgent(String name, String targetContainer) {
        try {
            if (Objects.equals(name, "manager")) {
                Helper.showNotification("Cannot move the manager agent.");
                return;
            }
            
            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
            msg.addReceiver(new AID(name, AID.ISLOCALNAME));
            msg.setContent("MOVE-REQUEST;" + targetContainer);
            send(msg);

            // update registry optimistically
            Helper.moveAgent(name, targetContainer);
            System.out.println("Requested move of '" + name + "' to " + targetContainer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleSendMessage(SendMessageCommand cmd) {
        String from = cmd.getFromAgent();
        String to = cmd.getToAgent();
        String content = cmd.getMessage();

        // Check target exists
        List<String> agents = Helper.getAllAgents();
        if (!agents.contains(to)) {
            String err = "Delivery failed. Target agent '" + to + "' not found.";
            System.out.println(err);
            // Notify sender's GUI about failure (so sender sees a message)
            Helper.notifyMessageReceived(from, err);
            return;
        }

        // Build ACL message and set the sender as the original agent name
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(new AID(to, AID.ISLOCALNAME));

        // Set the sender AID so recipient sees the original sender
        msg.setSender(new AID(from, AID.ISLOCALNAME));
        msg.setContent(content);

        send(msg);

        //show outgoing confirmation in sender UI
        Helper.notifyMessageReceived(from, "To " + to + ": " + content);
    }

    private void handleCreateContainer(String name) {
        try {
            if (Helper.containerExists(name)) {
                Helper.showNotification("Container '" + name + "' already exists.");
                return;
            }

            Helper.createContainer(name);
            System.out.println("Created container: " + name);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleDeleteContainer(String name) {
        try {
            if (!Helper.containerExists(name)) {
                Helper.showNotification("Container not found: " + name);
                return;
            }

            Helper.unregisterContainer(name);
            System.out.println("Deleted container: " + name);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
