import {
  pgTable,
  text,
  doublePrecision,
  integer,
  boolean,
  timestamp,
  uuid,
  bigserial,
  jsonb,
  bigint,
  uniqueIndex,
  index,
} from 'drizzle-orm/pg-core';

export const usersRbac = pgTable('users_rbac', {
  userId: text('user_id').primaryKey(),
  email: text('email').notNull(),
  fullName: text('full_name').notNull().default('Farmer'),
  role: text('role').notNull().default('farmer'), // farmer | agricultural_expert | content_editor | administrator
  emailVerified: boolean('email_verified').notNull().default(false),
  expertVerified: boolean('expert_verified').notNull().default(false),
  accountStatus: text('account_status').notNull().default('active'),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const farms = pgTable(
  'farms',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    ownerId: text('owner_id').notNull(),
    farmName: text('farm_name').notNull().default('Green Valley Shamba'),
    country: text('country').notNull().default('Kenya'),
    region: text('region').notNull().default('Rift Valley'),
    county: text('county').notNull().default('Nakuru'),
    townLocation: text('town_location').notNull().default(''),
    latitude: doublePrecision('latitude'),
    longitude: doublePrecision('longitude'),
    elevationM: doublePrecision('elevation_m'),
    sizeAcres: doublePrecision('size_acres').notNull().default(1.0),
    soilType: text('soil_type').notNull().default('Red Volcanic Loam'),
    waterAvailability: text('water_availability').notNull().default('Seasonal Rain + Tank'),
    farmingSystem: text('farming_system').notNull().default('Mixed Smallholder'),
    budgetKes: doublePrecision('budget_kes').notNull().default(50000),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farms_owner').on(t.ownerId)]
);

export const farmMembers = pgTable(
  'farm_members',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    farmId: uuid('farm_id').notNull(),
    memberUserId: text('member_user_id').notNull(),
    memberRole: text('member_role').notNull().default('worker'),
    invitedBy: text('invited_by').notNull(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_farm_members_unique').on(t.farmId, t.memberUserId)]
);

export const profiles = pgTable('profiles', {
  userId: text('user_id').primaryKey(),
  fullName: text('full_name').notNull(),
  email: text('email').notNull(),
  country: text('country').notNull().default('Kenya'),
  county: text('county').notNull().default('Nakuru'),
  townLocation: text('town_location').notNull().default(''),
  farmSizeAcres: doublePrecision('farm_size_acres').notNull().default(1.0),
  soilType: text('soil_type').notNull().default('Red Volcanic Loam'),
  waterAvailability: text('water_availability').notNull().default('Seasonal Rain + Tank'),
  farmingBudgetKes: doublePrecision('farming_budget_kes').notNull().default(50000),
  cropsCultivated: jsonb('crops_cultivated').$type<string[]>().notNull().default([]),
  livestockKept: jsonb('livestock_kept').$type<string[]>().notNull().default([]),
  farmingObjectives: jsonb('farming_objectives').$type<string[]>().notNull().default([]),
  preferredLanguage: text('preferred_language').notNull().default('en'),
  experienceLevel: text('experience_level').notNull().default('Intermediate'),
  farmingInterests: jsonb('farming_interests').$type<string[]>().notNull().default([]),
  aiFarmContextConsent: boolean('ai_farm_context_consent').notNull().default(true),
  avatarObjectKey: text('avatar_object_key').notNull().default(''),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const farmCrops = pgTable(
  'farm_crops',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    cropName: text('crop_name').notNull(),
    variety: text('variety').notNull().default('Standard'),
    farmLocation: text('farm_location').notNull().default('Main Plot'),
    areaAcres: doublePrecision('area_acres').notNull().default(1.0),
    plantingMethod: text('planting_method').notNull().default('Direct Seeding'),
    irrigationMethod: text('irrigation_method').notNull().default('Rainfed'),
    plantingDate: timestamp('planting_date', { withTimezone: true }).notNull().defaultNow(),
    expectedHarvestDays: integer('expected_harvest_days').notNull().default(90),
    growthStage: text('growth_stage').notNull().default('Planted'),
    status: text('status').notNull().default('Active'),
    waterUsageLiters: doublePrecision('water_usage_liters').notNull().default(0),
    actualYieldKg: doublePrecision('actual_yield_kg'),
    harvestNotes: text('harvest_notes').notNull().default(''),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_crops_user').on(t.userId)]
);

export const farmLivestock = pgTable(
  'farm_livestock',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    species: text('species').notNull(),
    herdName: text('herd_name').notNull().default('Main Flock / Herd'),
    headCount: integer('head_count').notNull().default(1),
    purpose: text('purpose').notNull().default('Mixed'),
    housingType: text('housing_type').notNull().default('Semi-Intensive'),
    vaccinationNotes: text('vaccination_notes').notNull().default(''),
    nextVaccinationAt: timestamp('next_vaccination_at', { withTimezone: true }),
    healthStatus: text('health_status').notNull().default('Healthy'),
    photoObjectKey: text('photo_object_key').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_livestock_user').on(t.userId)]
);

export const farmActivities = pgTable(
  'farm_activities',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    cropName: text('crop_name').notNull(),
    title: text('title').notNull(),
    category: text('category').notNull().default('Planting'),
    scheduledAt: timestamp('scheduled_at', { withTimezone: true }).notNull().defaultNow(),
    isCompleted: boolean('is_completed').notNull().default(false),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_activities_user').on(t.userId)]
);

export const farmExpenses = pgTable(
  'farm_expenses',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    category: text('category').notNull(),
    title: text('title').notNull(),
    amount: doublePrecision('amount').notNull(),
    currency: text('currency').notNull().default('KES'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_expenses_user').on(t.userId)]
);

export const farmIncome = pgTable(
  'farm_income',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    category: text('category').notNull(),
    title: text('title').notNull(),
    amount: doublePrecision('amount').notNull(),
    currency: text('currency').notNull().default('KES'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_income_user').on(t.userId)]
);

export const notifications = pgTable(
  'notifications',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    category: text('category').notNull(),
    title: text('title').notNull(),
    message: text('message').notNull(),
    isRead: boolean('is_read').notNull().default(false),
    dedupeKey: text('dedupe_key').notNull(),
    channel: text('channel').notNull().default('in_app'),
    deliveryStatus: text('delivery_status').notNull().default('sent'),
    retryCount: integer('retry_count').notNull().default(0),
    scheduledFor: timestamp('scheduled_for', { withTimezone: true }).notNull().defaultNow(),
    sentAt: timestamp('sent_at', { withTimezone: true }),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_notifications_dedupe').on(t.userId, t.dedupeKey)]
);

export const notificationPreferences = pgTable('notification_preferences', {
  userId: text('user_id').primaryKey(),
  inAppEnabled: boolean('in_app_enabled').notNull().default(true),
  emailEnabled: boolean('email_enabled').notNull().default(false),
  pushEnabled: boolean('push_enabled').notNull().default(true),
  weatherAlertsEnabled: boolean('weather_alerts_enabled').notNull().default(true),
  reminderHoursBefore: integer('reminder_hours_before').notNull().default(24),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const storedFiles = pgTable(
  'stored_files',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    bucket: text('bucket').notNull(),
    objectKey: text('object_key').notNull(),
    fileCategory: text('file_category').notNull().default('crop_photo'),
    mimeType: text('mime_type').notNull().default('image/jpeg'),
    sizeBytes: bigint('size_bytes', { mode: 'number' }).notNull().default(0),
    deletedAt: timestamp('deleted_at', { withTimezone: true }),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_stored_files_user').on(t.userId)]
);

export const cronJobRuns = pgTable(
  'cron_job_runs',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    jobName: text('job_name').notNull(),
    periodKey: text('period_key').notNull(),
    status: text('status').notNull(),
    attempts: integer('attempts').notNull().default(1),
    summaryJson: jsonb('summary_json').notNull().default({}),
    errorMessage: text('error_message').notNull().default(''),
    startedAt: timestamp('started_at', { withTimezone: true }).notNull().defaultNow(),
    finishedAt: timestamp('finished_at', { withTimezone: true }),
  },
  (t) => [uniqueIndex('idx_cron_job_period').on(t.jobName, t.periodKey)]
);

export const auditLogs = pgTable(
  'audit_logs',
  {
    id: bigserial('id', { mode: 'number' }).primaryKey(),
    actorUserId: text('actor_user_id').notNull(),
    actorRole: text('actor_role').notNull().default('farmer'),
    action: text('action').notNull(),
    resourceTable: text('resource_table').notNull(),
    resourceId: text('resource_id').notNull().default(''),
    ipAddress: text('ip_address').notNull().default(''),
    metadataJson: jsonb('metadata_json').notNull().default({}),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_audit_logs_created').on(t.createdAt)]
);

export const dataProviders = pgTable('data_providers', {
  providerKey: text('provider_key').primaryKey(),
  displayName: text('display_name').notNull(),
  category: text('category').notNull(),
  enabled: boolean('enabled').notNull().default(true),
  requiresSecret: boolean('requires_secret').notNull().default(false),
  envKey: text('env_key').notNull().default(''),
  lastSyncAt: timestamp('last_sync_at', { withTimezone: true }),
  lastStatus: text('last_status').notNull().default('ready'),
  freshnessMinutes: integer('freshness_minutes').notNull().default(60),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const weatherObservations = pgTable(
  'weather_observations',
  {
    id: bigserial('id', { mode: 'number' }).primaryKey(),
    farmId: uuid('farm_id'),
    country: text('country').notNull(),
    region: text('region').notNull(),
    latitude: doublePrecision('latitude').notNull(),
    longitude: doublePrecision('longitude').notNull(),
    elevationM: doublePrecision('elevation_m'),
    providerName: text('provider_name').notNull().default('Open-Meteo'),
    observationTime: text('observation_time').notNull(),
    temperatureC: doublePrecision('temperature_c').notNull(),
    humidityPct: integer('humidity_pct').notNull(),
    precipitationMm: doublePrecision('precipitation_mm').notNull(),
    windSpeedKmh: doublePrecision('wind_speed_kmh').notNull(),
    windDirectionDeg: integer('wind_direction_deg'),
    cloudCoverPct: integer('cloud_cover_pct'),
    weatherCode: integer('weather_code').notNull().default(0),
    isHistorical: boolean('is_historical').notNull().default(false),
    fetchedAt: timestamp('fetched_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_weather_obs_region_time').on(t.country, t.region, t.fetchedAt)]
);

export const weatherForecasts = pgTable(
  'weather_forecasts',
  {
    id: bigserial('id', { mode: 'number' }).primaryKey(),
    farmId: uuid('farm_id'),
    country: text('country').notNull(),
    region: text('region').notNull(),
    latitude: doublePrecision('latitude').notNull(),
    longitude: doublePrecision('longitude').notNull(),
    providerName: text('provider_name').notNull().default('Open-Meteo'),
    forecastDate: text('forecast_date').notNull(),
    tempMinC: doublePrecision('temp_min_c').notNull(),
    tempMaxC: doublePrecision('temp_max_c').notNull(),
    precipitationMm: doublePrecision('precipitation_mm').notNull(),
    rainProbabilityPct: integer('rain_probability_pct').notNull().default(0),
    windSpeedMaxKmh: doublePrecision('wind_speed_max_kmh'),
    fetchedAt: timestamp('fetched_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_weather_forecasts_region_date').on(t.country, t.region, t.forecastDate)]
);

export const weatherAlerts = pgTable(
  'weather_alerts',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    country: text('country').notNull(),
    region: text('region').notNull(),
    alertType: text('alert_type').notNull(),
    severity: text('severity').notNull().default('moderate'),
    title: text('title').notNull(),
    guidance: text('guidance').notNull(),
    uncertaintyNote: text('uncertainty_note').notNull(),
    isActive: boolean('is_active').notNull().default(true),
    detectedAt: timestamp('detected_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_weather_alerts_user').on(t.userId, t.detectedAt)]
);

export const plantingCalendars = pgTable(
  'planting_calendars',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    country: text('country').notNull(),
    region: text('region').notNull(),
    cropName: text('crop_name').notNull(),
    variety: text('variety').notNull().default('Standard'),
    primaryWindow: text('primary_window').notNull(),
    alternativeWindow: text('alternative_window').notNull(),
    landPrepGuidance: text('land_prep_guidance').notNull(),
    seedPrepGuidance: text('seed_prep_guidance').notNull(),
    waterManagementGuidance: text('water_management_guidance').notNull(),
    seasonalNotes: text('seasonal_notes').notNull(),
    risksAndUncertainties: text('risks_and_uncertainties').notNull(),
    explanation: text('explanation').notNull(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_planting_calendars_user').on(t.userId, t.createdAt)]
);

export const cropSuitabilityAssessments = pgTable(
  'crop_suitability_assessments',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    country: text('country').notNull(),
    region: text('region').notNull(),
    cropName: text('crop_name').notNull(),
    variety: text('variety').notNull().default('Standard'),
    suitabilityScore: integer('suitability_score').notNull(),
    environmentalFit: text('environmental_fit').notNull(),
    waterRequirements: text('water_requirements').notNull(),
    climateRisks: text('climate_risks').notNull(),
    soilLimitations: text('soil_limitations').notNull(),
    recommendedImprovements: text('recommended_improvements').notNull(),
    alternativeCrops: jsonb('alternative_crops').$type<string[]>().notNull().default([]),
    missingDataNotes: text('missing_data_notes').notNull().default(''),
    disclaimer: text('disclaimer').notNull(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_suitability_user').on(t.userId, t.createdAt)]
);

export const agriculturalRiskReports = pgTable(
  'agricultural_risk_reports',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    country: text('country').notNull(),
    region: text('region').notNull(),
    cropName: text('crop_name').notNull().default('General Farm'),
    overallRiskScore: integer('overall_risk_score').notNull(),
    riskCategory: text('risk_category').notNull(),
    weatherRiskScore: integer('weather_risk_score').notNull().default(0),
    soilWaterRiskScore: integer('soil_water_risk_score').notNull().default(0),
    pestDiseaseRiskScore: integer('pest_disease_risk_score').notNull().default(0),
    marketRiskScore: integer('market_risk_score').notNull().default(0),
    managementRiskScore: integer('management_risk_score').notNull().default(0),
    evidenceJson: jsonb('evidence_json').$type<string[]>().notNull().default([]),
    consequences: text('consequences').notNull(),
    mitigationSteps: jsonb('mitigation_steps').$type<string[]>().notNull().default([]),
    uncertaintyNote: text('uncertainty_note').notNull(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_risk_reports_user').on(t.userId, t.createdAt)]
);

export const farmingPredictions = pgTable(
  'farming_predictions',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    cropName: text('crop_name').notNull(),
    areaAcres: doublePrecision('area_acres').notNull().default(1.0),
    actualRecordedKg: doublePrecision('actual_recorded_kg'),
    historicalAvgKg: doublePrecision('historical_avg_kg').notNull(),
    formulaEstimateLowKg: doublePrecision('formula_estimate_low_kg').notNull(),
    formulaEstimateHighKg: doublePrecision('formula_estimate_high_kg').notNull(),
    aiScenarioKg: doublePrecision('ai_scenario_kg'),
    dataClassification: text('data_classification').notNull().default('transparent_formula_and_scenario'),
    assumptionsText: text('assumptions_text').notNull(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_predictions_user').on(t.userId, t.createdAt)]
);
