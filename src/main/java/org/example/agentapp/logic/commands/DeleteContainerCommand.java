package org.example.agentapp.logic.commands;
public class DeleteContainerCommand extends AgentCommand {
    public final String name;
    public DeleteContainerCommand(String name) { this.name = name; }
}