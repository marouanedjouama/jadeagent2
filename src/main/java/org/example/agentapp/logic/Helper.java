package org.example.agentapp.logic;

import jade.wrapper.ContainerController;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.*;

import jade.core.Runtime;
import jade.core.Profile;
import jade.core.ProfileImpl;

import java.util.function.Consumer;

import org.example.agentapp.logic.agents.AgentType;

public class Helper {
    private static final Map<String, ContainerController> containers = new ConcurrentHashMap<>();
    private static final Map<String, Set<String>> containerAgents = new ConcurrentHashMap<>(); // containerName -> set of local agent names
    private static final Map<String, String> agentToContainer = new ConcurrentHashMap<>(); // agentName -> containerName
    private static final Map<String, Consumer<String>> messageListeners = new ConcurrentHashMap<>(); // agentName -> callback
    private static Consumer<String> notificationCallback = null; // global (not per container or agent) notification callback
    private static final Runtime runtime = Runtime.instance();
    private static final Map<String, String> agentColors = new ConcurrentHashMap<>(); // agentName -> color
    private static final Map<String, AgentType> agentTypes = new ConcurrentHashMap<>(); // agentName -> AgentType
    private static final Random random = new Random();

    private static final String[] COLOR_PALETTE = {
        "#e74c3c", "#3498db", "#2ecc71", "#f39c12", "#9b59b6",
        "#1abc9c", "#e67e22", "#34495e", "#16a085", "#27ae60",
        "#2980b9", "#8e44ad", "#c0392b", "#d35400", "#7f8c8d"
    };


    // container management
    public static ContainerController getContainer(String name) {
        return containers.get(name);
    }

    public static void createContainer(String name) {
        if (containers.containsKey(name)) {
            showNotification("Container '" + name + "' already exists.");
            return;
        }
        Profile p = new ProfileImpl();
        p.setParameter(Profile.CONTAINER_NAME, name);
        ContainerController cc = runtime.createAgentContainer(p);
        registerContainer(name, cc);
    }

    public static List<String> getAllContainerNames() {
        return new ArrayList<>(containers.keySet());
    }

    public static boolean containerExists(String name) {
        return containers.containsKey(name);
    }

    public static void registerContainer(String name, ContainerController controller) {
        containers.put(name, controller);
        containerAgents.putIfAbsent(name, new CopyOnWriteArraySet<>()); // todo: what is copyonwritearrayset
    }

    public static void unregisterContainer(String name) {
        try {
            ContainerController cc = containers.remove(name);
            if (cc != null) {
                // kill all agents in this container
                Set<String> agents = containerAgents.getOrDefault(name, Set.of());
                for (String agent : agents) {
                    try {
                        cc.getAgent(agent).kill();
                        agentToContainer.remove(agent);
                    } catch (Exception ignored) {
                    }
                }
                cc.kill();
            }
            containerAgents.remove(name);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // agent management
    public static void registerAgent(String containerName, String agentName) {
        registerAgent(containerName, agentName, AgentType.REGULAR);
    }

    public static void registerAgent(String containerName, String agentName, AgentType agentType) {
        containerAgents.putIfAbsent(containerName, new CopyOnWriteArraySet<>());
        containerAgents.get(containerName).add(agentName);
        agentToContainer.put(agentName, containerName);
        agentTypes.put(agentName, agentType);
        // assign a random color to the agent if not already assigned
        agentColors.putIfAbsent(agentName, COLOR_PALETTE[random.nextInt(COLOR_PALETTE.length)]);
    }

    public static void unregisterAgent(String agentName) {
        String containerName = agentToContainer.remove(agentName);
        if (containerName != null) {
            Set<String> set = containerAgents.get(containerName);
            if (set != null) set.remove(agentName);
        }
        agentColors.remove(agentName);
        agentTypes.remove(agentName);
    }

    public static void moveAgent(String agentName, String targetContainer) {
        // preserve agent type when moving
        AgentType agentType = agentTypes.getOrDefault(agentName, AgentType.REGULAR);
        unregisterAgent(agentName);
        registerAgent(targetContainer, agentName, agentType);
    }

    public static List<String> getAllAgents() {
        return new ArrayList<>(agentToContainer.keySet());
    }

    public static boolean agentExists(String agentName) {
        return agentToContainer.containsKey(agentName);
    }

    public static String getContainerOfAgent(String agentName) {
        return agentToContainer.get(agentName);
    }

    public static AgentType getAgentType(String agentName) {
        return agentTypes.getOrDefault(agentName, AgentType.REGULAR);
    }

    // color management
    public static String getAgentColor(String agentName) {
        return agentColors.getOrDefault(agentName, "#000000");
    }

    // message listeners
    public static void registerMessageListener(String agentName, Consumer<String> listener) {
        if (agentName == null || listener == null) return;
        messageListeners.put(agentName, listener);
    }

    public static void unregisterMessageListener(String agentName) {
        if (agentName == null) return;
        messageListeners.remove(agentName);
    }

    public static void notifyMessageReceived(String agentName, String message) {
        if (agentName == null) return;
        Consumer<String> listener = messageListeners.get(agentName);
        if (listener != null) {
            try {
                listener.accept(message);
            } catch (Exception ignored) {
            }
        }
    }

    // alerts
    public static void setNotificationCallback(Consumer<String> callback) {
        notificationCallback = callback;
    }

    public static void showNotification(String message) {
        if (notificationCallback != null) {
            notificationCallback.accept(message);
        } else {
            System.out.println("[NOTIFICATION] " + message);
        }
    }

}
