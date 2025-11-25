package org.example.agentapp.logic.commands;

import org.example.agentapp.logic.agents.AgentType;

import java.util.ArrayList;
import java.util.List;

public class CreateCommand extends AgentCommand {
    public final String name;
    public final String container;
    private AgentType agentType;
    private List<String> services;

    public CreateCommand(String name, String container) {
        this.name = name;
        this.container = container;
        this.agentType = AgentType.REGULAR; // default
        this.services = new ArrayList<>();
    }

    public AgentType getAgentType() {
        return agentType;
    }

    public void setAgentType(AgentType agentType) {
        this.agentType = agentType;
    }

    public List<String> getServices() {
        return services;
    }

    public void setServices(List<String> services) {
        this.services = services;
    }
}