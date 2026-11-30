/** Input validation shared by the Cloudflare chat API and its Node tests. */
export function validateChatMessage(value) {
  if (typeof value !== "string") return null;
  const message = value.trim();
  if (!message || message.length > 4000) return null;
  return message;
}

export function validateChatMessageInput(value) {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const messageId = value.messageId;
  if (typeof messageId !== "string" || !/^[a-zA-Z0-9_-]{8,80}$/.test(messageId)) return null;
  const body = validateChatMessage(value.body);
  if (!body) return null;
  return { messageId, body };
}

export function normalizeChatCursor(value) {
  const parsed = Number.parseInt(String(value ?? "0"), 10);
  if (!Number.isFinite(parsed) || parsed < 0) return 0;
  return Math.min(parsed, 2147483647);
}
