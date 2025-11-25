package org.example.agentapp.logic.agents;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import org.example.agentapp.logic.Helper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ServiceProviderAgent extends Agent {
    private List<String> services = new ArrayList<>();

    @Override
    protected void setup() {
        System.out.println(getLocalName() + " (ServiceProvider) started.");

        setEnabledO2ACommunication(true, 0);

        // read service types from arguments
        Object[] args = getArguments();
        if (args != null && args.length > 0) {
            for (Object arg : args) {
                if (arg instanceof String) {
                    services.add((String) arg);
                }
            }
        }

        // register services in df
        registerServices();

        // behavior to handle request messages from consumers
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

                // handle move requests
                if (content.startsWith("MOVE-REQUEST;")) {
                    String[] p = content.split(";", 2);
                    if (p.length >= 2) {
                        String target = p[1];
                        System.out.println(getLocalName() + " moving to " + target);
                        jade.core.ContainerID cid = new jade.core.ContainerID(target, null);
                        doMove(cid);
                    }
                    return;
                }

                // handle service request messages
                if (msg.getPerformative() == ACLMessage.REQUEST) {
                    System.out.println(getLocalName() + " received service request from " + sender);
                    handleServiceRequest(msg);
                } else {
                    // regular message
                    Helper.notifyMessageReceived(getLocalName(), "From " + sender + ": " + content);
                }
            }
        });
    }

    private void registerServices() {
        if (services.isEmpty()) {
            System.out.println(getLocalName() + " has no services to register.");
            return;
        }

        try {
            DFAgentDescription dfd = new DFAgentDescription();
            dfd.setName(getAID());
            
            for (String serviceType : services) {
                ServiceDescription sd = new ServiceDescription();
                sd.setType(serviceType);
                sd.setName(getLocalName() + "-" + serviceType);
                dfd.addServices(sd);
                System.out.println(getLocalName() + " registering service: " + serviceType);
            }
            
            DFService.register(this, dfd);
            System.out.println(getLocalName() + " registered " + services.size() + " service(s) in DF");
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
    }

    private void handleServiceRequest(ACLMessage request) {
        String content = request.getContent();
        String sender = request.getSender().getLocalName();
        
        // parse the service type from content (format: "service_type" or "service_type:data")
        String[] parts = content.split(":", 2);
        String serviceType = parts[0];
        String data = parts.length > 1 ? parts[1] : "";

        ACLMessage reply = request.createReply();
        reply.setPerformative(ACLMessage.INFORM);
        String responseContent;

        switch (serviceType) {
            case "give-time":
                responseContent = LocalDateTime.now().toString();
                break;
            
            case "sing-happy-birthday":
                responseContent = "Happy birthday to you\nHappy birthday to you\nHappy birthday dear friend\nHappy birthday to you!";
                break;
            
            case "addition":
                try {
                    String[] numbers = data.trim().split("\\s+");
                    if (numbers.length >= 2) {
                        int a = Integer.parseInt(numbers[0]);
                        int b = Integer.parseInt(numbers[1]);
                        int sum = a + b;
                        responseContent = String.valueOf(sum);
                    } else {
                        responseContent = "ERROR: Need two numbers for addition";
                    }
                } catch (NumberFormatException e) {
                    responseContent = "ERROR: Invalid numbers provided";
                }
                break;
            
            default:
                responseContent = "ERROR: Unknown service type: " + serviceType;
                break;
        }

        reply.setContent(responseContent);
        send(reply);

        // notify gui
        Helper.notifyMessageReceived(getLocalName(), "From " + sender + ": " + content);
        Helper.notifyMessageReceived(getLocalName(), "To " + sender + ": " + responseContent);
    }

    @Override
    protected void takeDown() {
        // deregister from the df
        try {
            DFService.deregister(this);
            System.out.println(getLocalName() + " deregistered from DF");
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        
        // unregister gui listener
        Helper.unregisterMessageListener(getLocalName());
        super.takeDown();
    }
}

