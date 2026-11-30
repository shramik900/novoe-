import test from "node:test";
import assert from "node:assert/strict";
import { normalizeFamilySettings, validateFamilySettingsInput } from "../src/family-settings.js";

test("uses safe defaults when no settings are stored", () => {
  assert.deepEqual(normalizeFamilySettings(null), {
    allowLearning: true,
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 210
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
    daily_limit_minutes: 1999
  }), {
    allowLearning: true,
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 210
  });
});

test("accepts a complete parent policy update", () => {
  assert.deepEqual(validateFamilySettingsInput({
    allowLearning: false,
    allowGames: true,
    allowOlympiads: false,
    dailyLimitMinutes: 60
  }), {
    allowLearning: false,
    allowGames: true,
    allowOlympiads: false,
    dailyLimitMinutes: 60
  });
});

test("rejects partial, non-boolean, and out-of-range policy updates", () => {
  assert.equal(validateFamilySettingsInput({ allowLearning: true }), null);
  assert.equal(validateFamilySettingsInput({
    allowLearning: "false",
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 0
  }), null);
  assert.equal(validateFamilySettingsInput({
    allowLearning: true,
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 1441
  }), null);
});

test("accepts the new maximum daily limit of 24 hours", () => {
  assert.deepEqual(validateFamilySettingsInput({
    allowLearning: true,
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 1440
  }), {
    allowLearning: true,
    allowGames: true,
    allowOlympiads: true,
    dailyLimitMinutes: 1440
  });
  assert.equal(normalizeFamilySettings({
    allow_learning: 1,
    allow_games: 1,
    allow_olympiads: 1,
    daily_limit_minutes: 1440
  }).dailyLimitMinutes, 1440);
});
