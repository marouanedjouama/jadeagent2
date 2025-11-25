package org.example.agentapp.logic.commands;
public class MoveCommand extends AgentCommand {
    public final String name;
    public final String targetContainer;
    public MoveCommand(String name, String targetContainer) { this.name = name; this.targetContainer = targetContainer; }
}