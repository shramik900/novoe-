const defaults = {
  allowLearning: true,
  allowGames: true,
  allowOlympiads: true,
  dailyLimitMinutes: 210
};

export function normalizeFamilySettings(row) {
  if (!row) return { ...defaults };
  const bool = (value, fallback) => value === 0 || value === 1 ? value === 1 : fallback;
  const limit = Number(row.daily_limit_minutes);
  return {
    allowLearning: bool(row.allow_learning, defaults.allowLearning),
    allowGames: bool(row.allow_games, defaults.allowGames),
    allowOlympiads: bool(row.allow_olympiads, defaults.allowOlympiads),
    dailyLimitMinutes: Number.isInteger(limit) && limit >= 0 && limit <= 1440 ? limit : defaults.dailyLimitMinutes
  };
}

export function validateFamilySettingsInput(value) {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const keys = ["allowLearning", "allowGames", "allowOlympiads"];
  if (keys.some(key => typeof value[key] !== "boolean")) return null;
  const limit = value.dailyLimitMinutes;
  if (!Number.isInteger(limit) || limit < 0 || limit > 1440) return null;
  return {
    allowLearning: value.allowLearning,
    allowGames: value.allowGames,
    allowOlympiads: value.allowOlympiads,
    dailyLimitMinutes: limit
  };
}
