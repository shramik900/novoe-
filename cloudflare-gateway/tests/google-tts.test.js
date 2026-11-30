import test from "node:test";
import assert from "node:assert/strict";
import { GOOGLE_VOICES, resolveGoogleVoice } from "../src/google-tts.js";

test("maps lesson speech to Russian Aoede", () => {
  assert.equal(resolveGoogleVoice("lesson_aoede"), "ru-RU-Chirp3-HD-Aoede");
});

test("maps adventure speech to Russian Kore", () => {
  assert.equal(resolveGoogleVoice("adventure_kore"), "ru-RU-Chirp3-HD-Kore");
});

test("does not accept arbitrary or unsupported voice profiles", () => {
  assert.equal(resolveGoogleVoice("warm_female"), null);
  assert.equal(resolveGoogleVoice("male"), null);
  assert.deepEqual(Object.keys(GOOGLE_VOICES), ["lesson_aoede", "adventure_kore"]);
});
