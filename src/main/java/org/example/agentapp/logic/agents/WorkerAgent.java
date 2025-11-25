package org.example.agentapp.logic.agents;

import jade.core.Agent;
import jade.core.ContainerID;
import jade.lang.acl.ACLMessage;
import jade.core.behaviours.CyclicBehaviour;
import org.example.agentapp.logic.Helper;


public class WorkerAgent extends Agent {
    @Override
    protected void setup() {
        System.out.println(getLocalName() + " started.");

        // setEnabledO2ACommunication(true, 0);

        // behavior to process incoming acl messages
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

                // handle move requests specially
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

    @Override
    protected void takeDown() {
        // unregister gui listener on agent shutdown
        Helper.unregisterMessageListener(getLocalName());
        super.takeDown();
    }
}
