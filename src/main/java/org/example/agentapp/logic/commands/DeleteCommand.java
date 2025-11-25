package org.example.agentapp.logic.commands;
public class DeleteCommand extends AgentCommand {
    public final String name;
    public final String container;
    public DeleteCommand(String name, String container) { this.name = name; this.container = container; }
}