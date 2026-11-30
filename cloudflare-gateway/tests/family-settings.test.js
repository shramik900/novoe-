import test from "node:test";
import assert from "node:assert/strict";
import { normalizeFamilySettings } from "../src/family-settings.js";

test("uses safe defaults when no settings are stored", () => {
  assert.deepEqual(normalizeFamilySettings(null), {
    allowLearning: true,
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 0
  });
});

test("normalizes persisted boolean and daily limit settings", () => {
  assert.deepEqual(normalizeFamilySettings({
    allow_learning: 0,
    allow_games: 1,
    allow_olympiads: 0,
    daily_limit_minutes: 90
  }), {
    allowLearning: false,
    allowGames: true,
    allowOlympiads: false,
    dailyLimitMinutes: 90
  });
});

test("clamps malformed or out-of-range values to safe defaults", () => {
  assert.deepEqual(normalizeFamilySettings({
    allow_learning: "no",
    allow_games: -1,
    allow_olympiads: null,
    daily_limit_minutes: 999
  }), {
    allowLearning: true,
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 0
  });
});
