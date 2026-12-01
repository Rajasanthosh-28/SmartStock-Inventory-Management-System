import { Client } from "@stomp/stompjs";
import api from "./api";


export const getNotifications = async () => {
  const response = await api.get("/notifications");
  return response.data;
};

export const getUnreadNotifications = async () => {
  const response = await api.get("/notifications/unread");
  return response.data;
};

export const getUnreadCount = async () => {
  const response = await api.get("/notifications/unread-count");
  return response.data;
};

export const markNotificationRead = async (id) => {
  const response = await api.patch(`/notifications/${id}/read`);
  return response.data;
};

export const markAllNotificationsRead = async () => {
  const response = await api.patch("/notifications/read-all");
  return response.data;
};



export const connectNotificationSocket = ({
  onNotification,
  onUnreadCount,
  onConnected,
  onError
}) => {

  const token = sessionStorage.getItem("adminToken");

  if (!token) {
    console.error("Admin JWT token not found.");
    onError?.("Admin authentication token not found.");
    return null;
  }

  const client = new Client({
brokerURL: "wss://smartstock-backend-r5xq.onrender.com/ws-notifications",

    connectHeaders: {
      Authorization: `Bearer ${token}`
    },

    reconnectDelay: 5000,

    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,

    onConnect: () => {
      console.log("Notification WebSocket connected.");

      client.subscribe("/topic/notifications", (message) => {
        try {
          const notification = JSON.parse(message.body);
          onNotification?.(notification);
        } catch (error) {
          console.error("Notification parsing error:", error);
        }
      });

      client.subscribe(
        "/topic/notifications/unread-count",
        (message) => {
          try {
            const data = JSON.parse(message.body);
            onUnreadCount?.(data);
          } catch (error) {
            console.error("Unread count parsing error:", error);
          }
        }
      );

      onConnected?.();
    },

    onStompError: (frame) => {
      console.error("WebSocket STOMP error:", frame.headers);
      onError?.("Notification connection error.");
    },

    onWebSocketError: (error) => {
      console.error("WebSocket error:", error);
      onError?.("Unable to connect to notification server.");
    }
  });

  client.activate();

  return client;
};



export const disconnectNotificationSocket = async (client) => {
  if (client && client.active) {
    await client.deactivate();
    console.log("Notification WebSocket disconnected.");
  }
};