const GOOGLE_VOICES = Object.freeze({
  lesson_aoede: "ru-RU-Chirp3-HD-Aoede",
  adventure_kore: "ru-RU-Chirp3-HD-Kore"
});

function resolveGoogleVoice(profile) {
  return GOOGLE_VOICES[profile] || null;
}

function base64UrlBytes(bytes) {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function base64UrlText(value) {
  return base64UrlBytes(new TextEncoder().encode(value));
}

function pemToBytes(pem) {
  const clean = String(pem || "").replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, "");
  const binary = atob(clean);
  return Uint8Array.from(binary, c => c.charCodeAt(0));
}

let tokenCache = { email: "", token: "", expiresAt: 0 };

async function googleAccessToken(serviceAccountJson) {
  const account = JSON.parse(serviceAccountJson);
  if (!account.client_email || !account.private_key || !account.token_uri) {
    throw new Error("Google service-account JSON is missing client_email, private_key or token_uri");
  }
  if (tokenCache.email === account.client_email && tokenCache.expiresAt > Date.now() + 60000) {
    return tokenCache.token;
  }

  const now = Math.floor(Date.now() / 1000);
  const header = base64UrlText(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claims = base64UrlText(JSON.stringify({
    iss: account.client_email,
    scope: "https://www.googleapis.com/auth/cloud-platform",
    aud: account.token_uri,
    iat: now,
    exp: now + 3600
  }));
  const unsigned = header + "." + claims;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToBytes(account.private_key),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const signature = new Uint8Array(await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(unsigned)
  ));
  const assertion = unsigned + "." + base64UrlBytes(signature);
  const response = await fetch(account.token_uri, {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion
    })
  });
  const result = await response.json();
  if (!response.ok || !result.access_token) {
    throw new Error("Google OAuth token request failed: HTTP " + response.status);
  }
  tokenCache = {
    email: account.client_email,
    token: result.access_token,
    expiresAt: Date.now() + Number(result.expires_in || 3600) * 1000
  };
  return tokenCache.token;
}

function accountProjectId(serviceAccountJson) {
  return JSON.parse(serviceAccountJson).project_id || "";
}

async function synthesizeGoogleSpeech(text, profile, serviceAccountJson) {
  const voiceName = resolveGoogleVoice(profile);
  if (!voiceName) throw new Error("Unsupported Google voice profile");
  const token = await googleAccessToken(serviceAccountJson);
  const response = await fetch("https://texttospeech.googleapis.com/v1/text:synthesize", {
    method: "POST",
    headers: {
      authorization: "Bearer " + token,
      "content-type": "application/json",
      "x-goog-user-project": accountProjectId(serviceAccountJson)
    },
    body: JSON.stringify({
      input: { text },
      voice: { languageCode: "ru-RU", name: voiceName },
      audioConfig: { audioEncoding: "MP3" }
    })
  });
  const result = await response.json();
  if (!response.ok || !result.audioContent) {
    throw new Error("Google Text-to-Speech synthesis failed: HTTP " + response.status);
  }
  const binary = atob(result.audioContent);
  const audio = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) audio[i] = binary.charCodeAt(i);
  return audio;
}

export { GOOGLE_VOICES, resolveGoogleVoice, synthesizeGoogleSpeech };
