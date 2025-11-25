package org.example.agentapp.logic.commands;
public class CreateContainerCommand extends AgentCommand {
    public final String name;
    public CreateContainerCommand(String name) { this.name = name; }
}