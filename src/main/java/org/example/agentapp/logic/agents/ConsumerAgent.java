package org.example.agentapp.logic.agents;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import org.example.agentapp.logic.Helper;

public class ConsumerAgent extends Agent {
    
    @Override
    protected void setup() {
        System.out.println(getLocalName() + " (Consumer) started.");

        setEnabledO2ACommunication(true, 0);

        // behavior to handle incoming messages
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

                // handle inform messages (service responses)
                if (msg.getPerformative() == ACLMessage.INFORM) {
                    System.out.println(getLocalName() + " received service response from " + sender);
                    Helper.notifyMessageReceived(getLocalName(), "From " + sender + " (service): " + content);
                } else {
                    // regular message
                    Helper.notifyMessageReceived(getLocalName(), "From " + sender + ": " + content);
                }
            }
        });
        
        // behavior to handle service requests from gui (via o2a)
        addBehaviour(new CyclicBehaviour(this) {
            @Override
            public void action() {
                Object obj = getO2AObject();
                if (obj == null) {
                    block();
                    return;
                }
                
                if (obj instanceof ServiceRequest) {
                    ServiceRequest req = (ServiceRequest) obj;
                    handleServiceRequest(req);
                }
            }
        });
    }

    // searches the df for a provider of the specified service type
    // this is called fresh for each request to ensure we always have the latest providers
    private AID findServiceProvider(String serviceType) {
        try {
            DFAgentDescription template = new DFAgentDescription();
            ServiceDescription sd = new ServiceDescription();
            sd.setType(serviceType);
            template.addServices(sd);
            
            DFAgentDescription[] result = DFService.search(this, template);
            
            if (result.length > 0) {
                // return the first available provider
                AID provider = result[0].getName();
                System.out.println(getLocalName() + " found provider for " + serviceType + ": " + provider.getLocalName());
                return provider;
            } else {
                System.out.println(getLocalName() + " found no provider for " + serviceType);
                return null;
            }
        } catch (FIPAException fe) {
            fe.printStackTrace();
            return null;
        }
    }
    
    private void handleServiceRequest(ServiceRequest req) {
        // search for a fresh provider each time to handle dynamic provider changes
        AID provider = findServiceProvider(req.serviceType);
        
        if (provider == null) {
            String errorMsg = "ERROR: No provider available for " + req.serviceType;
            Helper.notifyMessageReceived(getLocalName(), errorMsg);
            System.out.println(getLocalName() + ": " + errorMsg);
            return;
        }
        
        ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
        request.addReceiver(provider);
        
        if (req.data != null && !req.data.isEmpty()) {
            request.setContent(req.serviceType + ":" + req.data);
        } else {
            request.setContent(req.serviceType);
        }
        
        send(request);
        
        System.out.println(getLocalName() + " sent " + req.serviceType + " request to " + provider.getLocalName());
        Helper.notifyMessageReceived(getLocalName(), "To " + provider.getLocalName() + ": " + request.getContent());
    }
    
    // inner class for service requests from gui
    public static class ServiceRequest {
        public String serviceType;
        public String data;
        
        public ServiceRequest(String serviceType, String data) {
            this.serviceType = serviceType;
            this.data = data;
        }
    }

    @Override
    protected void takeDown() {
        // unregister gui listener
        Helper.unregisterMessageListener(getLocalName());
        super.takeDown();
    }
}

