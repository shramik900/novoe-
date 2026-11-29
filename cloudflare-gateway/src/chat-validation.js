/** Input validation shared by the Cloudflare chat API and its Node tests. */
export function validateChatMessage(value) {
  if (typeof value !== "string") return null;
  const message = value.trim();
  if (!message || message.length > 4000) return null;
  return message;
}

export function normalizeChatCursor(value) {
  const parsed = Number.parseInt(String(value ?? "0"), 10);
  if (!Number.isFinite(parsed) || parsed < 0) return 0;
  return Math.min(parsed, 2147483647);
}
