package org.example.agentapp.logic.commands;
public class CreateCommand extends AgentCommand {
    public final String name;
    public final String container;
    public CreateCommand(String name, String container) { this.name = name; this.container = container; }
}