import test from "node:test";
import assert from "node:assert/strict";
import { validateChatMessage, validateChatMessageInput, normalizeChatCursor } from "../src/chat-validation.js";

test("accepts trimmed non-empty messages up to 4000 characters", () => {
  assert.equal(validateChatMessage("  Привет!  "), "Привет!");
  assert.equal(validateChatMessage("а".repeat(4000)), "а".repeat(4000));
});

test("rejects empty, non-string, and oversized messages", () => {
  assert.equal(validateChatMessage("   "), null);
  assert.equal(validateChatMessage(null), null);
  assert.equal(validateChatMessage("а".repeat(4001)), null);
});

test("accepts a chat envelope with a stable client message id", () => {
  assert.deepEqual(validateChatMessageInput({ messageId: "a1b2c3d4e5f6", body: "  Привет! " }), {
    messageId: "a1b2c3d4e5f6",
    body: "Привет!"
  });
});

test("rejects chat envelopes with invalid ids or message bodies", () => {
  assert.equal(validateChatMessageInput({ messageId: "bad", body: "Привет" }), null);
  assert.equal(validateChatMessageInput({ messageId: "a1b2c3d4e5f6", body: "   " }), null);
  assert.equal(validateChatMessageInput({ messageId: "a1b2c3d4e5f6", body: "а".repeat(4001) }), null);
  assert.equal(validateChatMessageInput(null), null);
});

test("normalizes invalid cursors to zero and clamps large values", () => {
  assert.equal(normalizeChatCursor("-1"), 0);
  assert.equal(normalizeChatCursor("abc"), 0);
  assert.equal(normalizeChatCursor("12"), 12);
  assert.equal(normalizeChatCursor("999999999999"), 2147483647);
});
