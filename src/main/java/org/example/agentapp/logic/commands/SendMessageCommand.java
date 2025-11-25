package org.example.agentapp.logic.commands;

public class SendMessageCommand extends AgentCommand {
    private final String fromAgent;
    private final String toAgent;
    private final String message;

    public SendMessageCommand(String fromAgent, String toAgent, String message) {
        this.fromAgent = fromAgent;
        this.toAgent = toAgent;
        this.message = message;
    }

    public String getFromAgent() {
        return fromAgent;
    }

    public String getToAgent() {
        return toAgent;
    }

    public String getMessage() {
        return message;
    }
}
