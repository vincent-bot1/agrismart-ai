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
    districtLocality: text('district_locality').notNull().default(''),
    landUnit: text('land_unit').notNull().default('Acres'),
    terrain: text('terrain').notNull().default('Gentle Slope'),
    mainCropsJson: jsonb('main_crops_json').$type<string[]>().notNull().default([]),
    livestockCategoriesJson: jsonb('livestock_categories_json').$type<string[]>().notNull().default([]),
    irrigationMethod: text('irrigation_method').notNull().default('Rainfed'),
    description: text('description').notNull().default(''),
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
    farmId: uuid('farm_id'),
    plotName: text('plot_name').notNull().default('Main Plot'),
    cropName: text('crop_name').notNull(),
    title: text('title').notNull(),
    category: text('category').notNull().default('Planting'),
    scheduledAt: timestamp('scheduled_at', { withTimezone: true }).notNull().defaultNow(),
    isCompleted: boolean('is_completed').notNull().default(false),
    status: text('status').notNull().default('Pending'),
    priority: text('priority').notNull().default('Medium'),
    assignedMemberName: text('assigned_member_name').notNull().default(''),
    assignedMemberUserId: text('assigned_member_user_id').notNull().default(''),
    seasonLabel: text('season_label').notNull().default(''),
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
    farmId: uuid('farm_id'),
    farmName: text('farm_name').notNull().default('Main Farm'),
    category: text('category').notNull(),
    title: text('title').notNull(),
    amount: doublePrecision('amount').notNull(),
    currency: text('currency').notNull().default('KES'),
    cropOrActivity: text('crop_or_activity').notNull().default(''),
    expenseDate: timestamp('expense_date', { withTimezone: true }).notNull().defaultNow(),
    receiptObjectKey: text('receipt_object_key').notNull().default(''),
    fxRateNote: text('fx_rate_note').notNull().default('KES base; reference rates updated 2026-03-01'),
    notes: text('notes').notNull().default(''),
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
    processingStatus: text('processing_status').notNull().default('pending'),
    processingNotes: text('processing_notes').notNull().default(''),
    processedAt: timestamp('processed_at', { withTimezone: true }),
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

export const cropHealthReports = pgTable(
  'crop_health_reports',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    cropName: text('crop_name').notNull(),
    growthStage: text('growth_stage').notNull().default('Vegetative'),
    farmLocation: text('farm_location').notNull().default(''),
    growingConditions: text('growing_conditions').notNull().default(''),
    visibleSymptoms: text('visible_symptoms').notNull(),
    cropIdentification: text('crop_identification').notNull().default(''),
    possibleCausesJson: jsonb('possible_causes_json').$type<string[]>().notNull().default([]),
    nutrientDeficiencyJson: jsonb('nutrient_deficiency_json').$type<string[]>().notNull().default([]),
    environmentalStressJson: jsonb('environmental_stress_json').$type<string[]>().notNull().default([]),
    safeManagementJson: jsonb('safe_management_json').$type<string[]>().notNull().default([]),
    preventionStepsJson: jsonb('prevention_steps_json').$type<string[]>().notNull().default([]),
    whenToContactExpert: text('when_to_contact_expert').notNull().default(''),
    uncertaintyExplanation: text('uncertainty_explanation').notNull().default(''),
    confidenceLabel: text('confidence_label').notNull().default('AI Preliminary Assessment (Not a Lab Diagnosis)'),
    assessmentSource: text('assessment_source').notNull().default('ai_preliminary'),
    status: text('status').notNull().default('under_observation'),
    followUpNotes: text('follow_up_notes').notNull().default(''),
    expertReviewNotes: text('expert_review_notes').notNull().default(''),
    imageObjectKey: text('image_object_key').notNull().default(''),
    isAiGenerated: boolean('is_ai_generated').notNull().default(true),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_crop_health_reports_user').on(t.userId, t.createdAt)]
);

export const cropHealthImages = pgTable(
  'crop_health_images',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    reportId: uuid('report_id'),
    userId: text('user_id').notNull(),
    bucket: text('bucket').notNull().default('crop-photos'),
    objectKey: text('object_key').notNull(),
    mimeType: text('mime_type').notNull().default('image/jpeg'),
    sizeBytes: bigint('size_bytes', { mode: 'number' }).notNull().default(0),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_crop_health_images_user').on(t.userId, t.reportId)]
);

export const cropAssessmentQuestions = pgTable(
  'crop_assessment_questions',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    reportId: uuid('report_id').notNull(),
    userId: text('user_id').notNull(),
    questionText: text('question_text').notNull(),
    farmerAnswer: text('farmer_answer').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_crop_assess_q_report').on(t.reportId, t.createdAt)]
);

export const cropDiseaseKnowledge = pgTable(
  'crop_disease_knowledge',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    slug: text('slug').notNull(),
    problemName: text('problem_name').notNull(),
    category: text('category').notNull(),
    affectedCropsJson: jsonb('affected_crops_json').$type<string[]>().notNull().default([]),
    visibleSymptoms: text('visible_symptoms').notNull(),
    associatedConditions: text('associated_conditions').notNull(),
    confusedWith: text('confused_with').notNull().default(''),
    preventionInfo: text('prevention_info').notNull(),
    safeManagementGuidance: text('safe_management_guidance').notNull(),
    referenceSources: text('reference_sources').notNull().default('KALRO / FAO'),
    sourceUrl: text('source_url').notNull().default(''),
    lastReviewedDate: text('last_reviewed_date').notNull().default('2026-03-01'),
    verificationStatus: text('verification_status').notNull().default('pending_review'),
    submittedByUserId: text('submitted_by_user_id').notNull().default('system'),
    reviewedBy: text('reviewed_by').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_crop_disease_kb_slug').on(t.slug)]
);

export const cropPestKnowledge = pgTable(
  'crop_pest_knowledge',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    slug: text('slug').notNull(),
    pestName: text('pest_name').notNull(),
    category: text('category').notNull(),
    affectedCropsJson: jsonb('affected_crops_json').$type<string[]>().notNull().default([]),
    visibleSymptoms: text('visible_symptoms').notNull(),
    associatedConditions: text('associated_conditions').notNull(),
    confusedWith: text('confused_with').notNull().default(''),
    preventionInfo: text('prevention_info').notNull(),
    safeManagementGuidance: text('safe_management_guidance').notNull(),
    referenceSources: text('reference_sources').notNull().default('FAO / CABI / KALRO'),
    sourceUrl: text('source_url').notNull().default(''),
    lastReviewedDate: text('last_reviewed_date').notNull().default('2026-03-01'),
    verificationStatus: text('verification_status').notNull().default('pending_review'),
    submittedByUserId: text('submitted_by_user_id').notNull().default('system'),
    reviewedBy: text('reviewed_by').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_crop_pest_kb_slug').on(t.slug)]
);

export const livestockGroups = pgTable(
  'livestock_groups',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    groupName: text('group_name').notNull(),
    species: text('species').notNull(),
    breed: text('breed').notNull().default('Mixed / Local'),
    headCount: integer('head_count').notNull().default(1),
    productionCategory: text('production_category').notNull().default('Mixed'),
    farmLocation: text('farm_location').notNull().default(''),
    feedingObservations: text('feeding_observations').notNull().default(''),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_livestock_groups_user').on(t.userId, t.createdAt)]
);

export const livestockAnimals = pgTable(
  'livestock_animals',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    groupId: uuid('group_id'),
    animalTagOrName: text('animal_tag_or_name').notNull(),
    species: text('species').notNull(),
    breed: text('breed').notNull().default('Mixed / Local'),
    ageLabel: text('age_label').notNull().default('Adult'),
    sex: text('sex').notNull().default('Female'),
    farmLocation: text('farm_location').notNull().default(''),
    productionCategory: text('production_category').notNull().default('Dairy / Meat / Eggs'),
    feedingObservations: text('feeding_observations').notNull().default(''),
    productionObservations: text('production_observations').notNull().default(''),
    healthStatus: text('health_status').notNull().default('Routine observation'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_livestock_animals_user').on(t.userId, t.createdAt)]
);

export const livestockHealthReports = pgTable(
  'livestock_health_reports',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    animalId: uuid('animal_id'),
    groupId: uuid('group_id'),
    species: text('species').notNull(),
    animalOrGroupLabel: text('animal_or_group_label').notNull(),
    appetiteChanges: text('appetite_changes').notNull().default(''),
    activityChanges: text('activity_changes').notNull().default(''),
    visibleAbnormalities: text('visible_abnormalities').notNull().default(''),
    productionChanges: text('production_changes').notNull().default(''),
    respiratoryOrDigestive: text('respiratory_or_digestive').notNull().default(''),
    behaviorChanges: text('behavior_changes').notNull().default(''),
    otherSymptoms: text('other_symptoms').notNull().default(''),
    possibleExplanationsJson: jsonb('possible_explanations_json').$type<string[]>().notNull().default([]),
    educationalGuidance: text('educational_guidance').notNull(),
    followUpQuestionsJson: jsonb('follow_up_questions_json').$type<string[]>().notNull().default([]),
    urgencyCategory: text('urgency_category').notNull().default('Routine observation'),
    vetDisclaimer: text('vet_disclaimer').notNull().default('AI cannot confirm animal diseases or replace a qualified veterinarian.'),
    assessmentSource: text('assessment_source').notNull().default('ai_preliminary'),
    status: text('status').notNull().default('under_observation'),
    followUpNotes: text('follow_up_notes').notNull().default(''),
    expertReviewNotes: text('expert_review_notes').notNull().default(''),
    imageObjectKey: text('image_object_key').notNull().default(''),
    isAiGenerated: boolean('is_ai_generated').notNull().default(true),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_livestock_health_reports_user').on(t.userId, t.createdAt)]
);

export const livestockHealthImages = pgTable(
  'livestock_health_images',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    reportId: uuid('report_id'),
    userId: text('user_id').notNull(),
    bucket: text('bucket').notNull().default('crop-photos'),
    objectKey: text('object_key').notNull(),
    mimeType: text('mime_type').notNull().default('image/jpeg'),
    sizeBytes: bigint('size_bytes', { mode: 'number' }).notNull().default(0),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_livestock_health_images_user').on(t.userId, t.reportId)]
);

export const livestockVaccinationRecords = pgTable(
  'livestock_vaccination_records',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    animalId: uuid('animal_id'),
    groupId: uuid('group_id'),
    species: text('species').notNull(),
    animalOrGroupLabel: text('animal_or_group_label').notNull(),
    vaccineOrCheckName: text('vaccine_or_check_name').notNull(),
    scheduleSource: text('schedule_source').notNull().default('Configurable Local Veterinary Guidance'),
    administeredDate: timestamp('administered_date', { withTimezone: true }),
    nextDueDate: timestamp('next_due_date', { withTimezone: true }),
    providerName: text('provider_name').notNull().default(''),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_livestock_vax_user_due').on(t.userId, t.nextDueDate)]
);

export const livestockVeterinaryVisits = pgTable(
  'livestock_veterinary_visits',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    animalId: uuid('animal_id'),
    groupId: uuid('group_id'),
    species: text('species').notNull(),
    animalOrGroupLabel: text('animal_or_group_label').notNull(),
    visitType: text('visit_type').notNull().default('vet_visit'),
    veterinarianName: text('veterinarian_name').notNull().default(''),
    visitDate: timestamp('visit_date', { withTimezone: true }).notNull().defaultNow(),
    findings: text('findings').notNull().default(''),
    professionalRecommendations: text('professional_recommendations').notNull().default(''),
    nextCheckDate: timestamp('next_check_date', { withTimezone: true }),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_livestock_vet_user_date').on(t.userId, t.visitDate)]
);

export const livestockCareReminders = pgTable(
  'livestock_care_reminders',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    animalId: uuid('animal_id'),
    groupId: uuid('group_id'),
    reminderType: text('reminder_type').notNull().default('vaccination'),
    title: text('title').notNull(),
    species: text('species').notNull(),
    dueDate: timestamp('due_date', { withTimezone: true }).notNull(),
    isCompleted: boolean('is_completed').notNull().default(false),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_livestock_reminders_user_due').on(t.userId, t.isCompleted, t.dueDate)]
);

export const agriculturalExpertReviews = pgTable(
  'agricultural_expert_reviews',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    targetType: text('target_type').notNull(),
    targetId: text('target_id').notNull(),
    requestedByUserId: text('requested_by_user_id').notNull(),
    assignedReviewerId: text('assigned_reviewer_id').notNull().default(''),
    status: text('status').notNull().default('pending'),
    reviewerNotes: text('reviewer_notes').notNull().default(''),
    reviewedAt: timestamp('reviewed_at', { withTimezone: true }),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_expert_reviews_status').on(t.status, t.createdAt)]
);

export const healthAssessmentFeedback = pgTable(
  'health_assessment_feedback',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    targetType: text('target_type').notNull(),
    targetId: text('target_id').notNull(),
    rating: integer('rating').notNull().default(5),
    helpful: boolean('helpful').notNull().default(true),
    reportedFailure: boolean('reported_failure').notNull().default(false),
    feedbackNotes: text('feedback_notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_health_feedback_target').on(t.targetType, t.createdAt)]
);

export const farmPlots = pgTable(
  'farm_plots',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    farmName: text('farm_name').notNull().default('Main Farm'),
    plotName: text('plot_name').notNull(),
    plotCode: text('plot_code').notNull().default('PLOT-A'),
    sizeValue: doublePrecision('size_value').notNull().default(1.0),
    sizeUnit: text('size_unit').notNull().default('Acres'),
    sizeAcres: doublePrecision('size_acres').notNull().default(1.0),
    soilType: text('soil_type').notNull().default('Red Volcanic Loam'),
    currentCrop: text('current_crop').notNull().default(''),
    previousCrop: text('previous_crop').notNull().default(''),
    rotationHistoryJson: jsonb('rotation_history_json').$type<string[]>().notNull().default([]),
    plantingDate: timestamp('planting_date', { withTimezone: true }),
    expectedHarvestDate: timestamp('expected_harvest_date', { withTimezone: true }),
    irrigationMethod: text('irrigation_method').notNull().default('Rainfed'),
    fieldStatus: text('field_status').notNull().default('Active'),
    layoutRow: integer('layout_row').notNull().default(0),
    layoutCol: integer('layout_col').notNull().default(0),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_plots_user_farm').on(t.userId, t.farmId)]
);

export const irrigationLogs = pgTable(
  'irrigation_logs',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    plotId: uuid('plot_id'),
    farmName: text('farm_name').notNull().default('Main Farm'),
    plotName: text('plot_name').notNull().default('Main Plot'),
    cropName: text('crop_name').notNull(),
    growthStage: text('growth_stage').notNull().default('Vegetative'),
    soilType: text('soil_type').notNull().default('Red Volcanic Loam'),
    plotSizeAcres: doublePrecision('plot_size_acres').notNull().default(1.0),
    irrigationMethod: text('irrigation_method').notNull().default('Drip'),
    waterSource: text('water_source').notNull().default('Rainwater Tank'),
    waterAppliedLiters: doublePrecision('water_applied_liters').notNull().default(0),
    durationMinutes: integer('duration_minutes').notNull().default(0),
    recentRainfallMm: doublePrecision('recent_rainfall_mm').notNull().default(0),
    soilMoistureObservation: text('soil_moisture_observation').notNull().default('Moist'),
    waterAvailabilityNote: text('water_availability_note').notNull().default('Adequate'),
    measurementSource: text('measurement_source').notNull().default('farmer_observation'),
    weatherContext: text('weather_context').notNull().default(''),
    scheduledNextAt: timestamp('scheduled_next_at', { withTimezone: true }),
    loggedAt: timestamp('logged_at', { withTimezone: true }).notNull().defaultNow(),
    notes: text('notes').notNull().default(''),
  },
  (t) => [index('idx_irrigation_logs_user_date').on(t.userId, t.loggedAt)]
);

export const soilTests = pgTable(
  'soil_tests',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    plotId: uuid('plot_id'),
    farmName: text('farm_name').notNull().default('Main Farm'),
    plotName: text('plot_name').notNull().default('Main Plot'),
    soilType: text('soil_type').notNull().default('Red Volcanic Loam'),
    phValue: doublePrecision('ph_value'),
    organicMatterPct: doublePrecision('organic_matter_pct'),
    nitrogenLevel: text('nitrogen_level').notNull().default('Not tested'),
    phosphorusLevel: text('phosphorus_level').notNull().default('Not tested'),
    potassiumLevel: text('potassium_level').notNull().default('Not tested'),
    labTested: boolean('lab_tested').notNull().default(false),
    labOrSourceName: text('lab_or_source_name').notNull().default('Farmer Field Observation'),
    observations: text('observations').notNull().default(''),
    conservationPractices: text('conservation_practices').notNull().default(''),
    testDate: timestamp('test_date', { withTimezone: true }).notNull().defaultNow(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_soil_tests_user_date').on(t.userId, t.testDate)]
);

export const farmIncomeSales = pgTable(
  'farm_income_sales',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    farmName: text('farm_name').notNull().default('Main Farm'),
    saleCategory: text('sale_category').notNull().default('Crop Sale'),
    itemName: text('item_name').notNull(),
    quantity: doublePrecision('quantity').notNull().default(1.0),
    unit: text('unit').notNull().default('kg'),
    unitPrice: doublePrecision('unit_price').notNull().default(0),
    totalAmount: doublePrecision('total_amount').notNull().default(0),
    currency: text('currency').notNull().default('KES'),
    buyerName: text('buyer_name').notNull().default(''),
    saleDate: timestamp('sale_date', { withTimezone: true }).notNull().defaultNow(),
    fxRateNote: text('fx_rate_note').notNull().default('KES base; reference rates updated 2026-03-01'),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_income_sales_user_date').on(t.userId, t.saleDate)]
);

export const cropHarvests = pgTable(
  'crop_harvests',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    plotId: uuid('plot_id'),
    farmName: text('farm_name').notNull().default('Main Farm'),
    plotName: text('plot_name').notNull().default('Main Plot'),
    cropName: text('crop_name').notNull(),
    variety: text('variety').notNull().default('Standard'),
    seasonLabel: text('season_label').notNull().default('2026 Season A'),
    areaAcres: doublePrecision('area_acres').notNull().default(1.0),
    plantingDate: timestamp('planting_date', { withTimezone: true }),
    expectedYieldKg: doublePrecision('expected_yield_kg'),
    actualYieldKg: doublePrecision('actual_yield_kg'),
    harvestDate: timestamp('harvest_date', { withTimezone: true }).notNull().defaultNow(),
    yieldUnit: text('yield_unit').notNull().default('kg'),
    qualityGrade: text('quality_grade').notNull().default('Grade A'),
    postHarvestLossKg: doublePrecision('post_harvest_loss_kg').notNull().default(0),
    storageLocation: text('storage_location').notNull().default('On-farm Dry Store'),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_crop_harvests_user_date').on(t.userId, t.harvestDate)]
);

export const farmAssets = pgTable(
  'farm_assets',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    farmId: uuid('farm_id'),
    plotId: uuid('plot_id'),
    assetName: text('asset_name').notNull(),
    assetCategory: text('asset_category').notNull().default('Tools'),
    assignedFarmName: text('assigned_farm_name').notNull().default('Main Farm'),
    assignedPlotName: text('assigned_plot_name').notNull().default(''),
    purchaseDate: timestamp('purchase_date', { withTimezone: true }),
    purchaseCost: doublePrecision('purchase_cost').notNull().default(0),
    currency: text('currency').notNull().default('KES'),
    conditionStatus: text('condition_status').notNull().default('Good'),
    lastMaintenanceDate: timestamp('last_maintenance_date', { withTimezone: true }),
    nextMaintenanceDate: timestamp('next_maintenance_date', { withTimezone: true }),
    maintenanceNotes: text('maintenance_notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_farm_assets_user_maint').on(t.userId, t.nextMaintenanceDate)]
);

export const assetMaintenanceLogs = pgTable(
  'asset_maintenance_logs',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    assetId: uuid('asset_id').notNull(),
    serviceDate: timestamp('service_date', { withTimezone: true }).notNull().defaultNow(),
    serviceType: text('service_type').notNull().default('Routine Service'),
    cost: doublePrecision('cost').notNull().default(0),
    currency: text('currency').notNull().default('KES'),
    performedBy: text('performed_by').notNull().default(''),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_asset_maint_logs_asset').on(t.assetId, t.serviceDate)]
);

export const marketplaceProfiles = pgTable('marketplace_profiles', {
  userId: text('user_id').primaryKey(),
  displayName: text('display_name').notNull().default('AgriSmart Member'),
  accountRole: text('account_role').notNull().default('Farmer'),
  buyerCategory: text('buyer_category').notNull().default(''),
  organizationName: text('organization_name').notNull().default(''),
  country: text('country').notNull().default('Kenya'),
  region: text('region').notNull().default('Nakuru'),
  preferredCurrency: text('preferred_currency').notNull().default('KES'),
  preferredUnit: text('preferred_unit').notNull().default('kg'),
  contactPreference: text('contact_preference').notNull().default('In-App Inquiry Only'),
  publicPhone: text('public_phone').notNull().default(''),
  publicEmail: text('public_email').notNull().default(''),
  shareContactPublicly: boolean('share_contact_publicly').notNull().default(false),
  bio: text('bio').notNull().default(''),
  verificationStatus: text('verification_status').notNull().default('Unverified'),
  verifiedBy: text('verified_by').notNull().default(''),
  verifiedAt: timestamp('verified_at', { withTimezone: true }),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const marketplaceCategories = pgTable('marketplace_categories', {
  slug: text('slug').primaryKey(),
  name: text('name').notNull(),
  section: text('section').notNull().default('produce'),
  sortOrder: integer('sort_order').notNull().default(100),
  isActive: boolean('is_active').notNull().default(true),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const marketplaceListings = pgTable(
  'marketplace_listings',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    sellerId: text('seller_id').notNull(),
    farmId: uuid('farm_id'),
    sellerDisplayName: text('seller_display_name').notNull().default('Farmer'),
    listingType: text('listing_type').notNull().default('produce'),
    title: text('title').notNull(),
    category: text('category').notNull(),
    description: text('description').notNull().default(''),
    availableQuantity: doublePrecision('available_quantity').notNull(),
    unit: text('unit').notNull().default('kg'),
    askingPrice: doublePrecision('asking_price').notNull(),
    currency: text('currency').notNull().default('KES'),
    country: text('country').notNull().default('Kenya'),
    region: text('region').notNull().default('Nakuru'),
    collectionDeliveryLocation: text('collection_delivery_location').notNull().default(''),
    harvestDate: text('harvest_date').notNull().default(''),
    qualityGrade: text('quality_grade').notNull().default(''),
    availabilityStatus: text('availability_status').notNull().default('Available'),
    contactPreference: text('contact_preference').notNull().default('In-App Inquiry Only'),
    verificationStatus: text('verification_status').notNull().default('Unverified'),
    moderationStatus: text('moderation_status').notNull().default('pending_review'),
    isFeatured: boolean('is_featured').notNull().default(false),
    expiresAt: timestamp('expires_at', { withTimezone: true }).notNull().defaultNow(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_listings_seller').on(t.sellerId, t.createdAt)]
);

export const marketplaceListingImages = pgTable(
  'marketplace_listing_images',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    listingId: uuid('listing_id').notNull(),
    userId: text('user_id').notNull(),
    bucket: text('bucket').notNull().default('crop-photos'),
    objectKey: text('object_key').notNull(),
    mimeType: text('mime_type').notNull().default('image/jpeg'),
    sizeBytes: bigint('size_bytes', { mode: 'number' }).notNull().default(0),
    sortOrder: integer('sort_order').notNull().default(0),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_listing_imgs_listing').on(t.listingId, t.sortOrder)]
);

export const buyerRequirements = pgTable(
  'buyer_requirements',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    buyerId: text('buyer_id').notNull(),
    buyerDisplayName: text('buyer_display_name').notNull().default('Buyer'),
    buyerCategory: text('buyer_category').notNull().default('Wholesalers'),
    productNeeded: text('product_needed').notNull(),
    category: text('category').notNull().default('Other agricultural products'),
    quantityRequired: doublePrecision('quantity_required').notNull(),
    unit: text('unit').notNull().default('kg'),
    preferredPriceMin: doublePrecision('preferred_price_min'),
    preferredPriceMax: doublePrecision('preferred_price_max'),
    currency: text('currency').notNull().default('KES'),
    country: text('country').notNull().default('Kenya'),
    region: text('region').notNull().default('Nairobi'),
    deliveryPreference: text('delivery_preference').notNull().default('Buyer Collection or Delivery'),
    requiredDeliveryDate: text('required_delivery_date').notNull().default(''),
    qualityRequirements: text('quality_requirements').notNull().default(''),
    additionalInfo: text('additional_info').notNull().default(''),
    status: text('status').notNull().default('Open'),
    expiresAt: timestamp('expires_at', { withTimezone: true }).notNull().defaultNow(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_buyer_req_buyer').on(t.buyerId, t.createdAt)]
);

export const marketplaceInquiries = pgTable(
  'marketplace_inquiries',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    listingId: uuid('listing_id'),
    requirementId: uuid('requirement_id'),
    senderId: text('sender_id').notNull(),
    recipientId: text('recipient_id').notNull(),
    senderName: text('sender_name').notNull().default('Member'),
    recipientName: text('recipient_name').notNull().default('Member'),
    subject: text('subject').notNull(),
    status: text('status').notNull().default('New'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_inquiries_participants').on(t.senderId, t.recipientId, t.updatedAt)]
);

export const marketplaceOffers = pgTable(
  'marketplace_offers',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    inquiryId: uuid('inquiry_id').notNull(),
    proposerId: text('proposer_id').notNull(),
    proposedQuantity: doublePrecision('proposed_quantity').notNull(),
    unit: text('unit').notNull().default('kg'),
    proposedUnitPrice: doublePrecision('proposed_unit_price').notNull(),
    currency: text('currency').notNull().default('KES'),
    deliveryTerms: text('delivery_terms').notNull().default(''),
    status: text('status').notNull().default('Submitted'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_offers_inquiry').on(t.inquiryId, t.createdAt)]
);

export const marketplaceMessages = pgTable(
  'marketplace_messages',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    inquiryId: uuid('inquiry_id').notNull(),
    senderId: text('sender_id').notNull(),
    senderName: text('sender_name').notNull().default('Member'),
    messageText: text('message_text').notNull(),
    sharedContactInfo: text('shared_contact_info').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_messages_inquiry').on(t.inquiryId, t.createdAt)]
);

export const supplierProfiles = pgTable(
  'supplier_profiles',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    businessName: text('business_name').notNull(),
    description: text('description').notNull().default(''),
    country: text('country').notNull().default('Kenya'),
    region: text('region').notNull().default('Nakuru'),
    contactInfo: text('contact_info').notNull().default(''),
    categoriesJson: jsonb('categories_json').$type<string[]>().notNull().default([]),
    websiteUrl: text('website_url').notNull().default(''),
    verificationStatus: text('verification_status').notNull().default('Pending review'),
    verifiedBy: text('verified_by').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_supplier_profiles_search').on(t.verificationStatus, t.country, t.region)]
);

export const supplierProducts = pgTable(
  'supplier_products',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    supplierId: uuid('supplier_id').notNull(),
    userId: text('user_id').notNull(),
    productName: text('product_name').notNull(),
    category: text('category').notNull(),
    description: text('description').notNull().default(''),
    price: doublePrecision('price').notNull().default(0),
    currency: text('currency').notNull().default('KES'),
    unit: text('unit').notNull().default('unit'),
    photoObjectKey: text('photo_object_key').notNull().default(''),
    availabilityStatus: text('availability_status').notNull().default('Available'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_supplier_products_supplier').on(t.supplierId, t.category)]
);

export const supplierVerificationRequests = pgTable('supplier_verification_requests', {
  id: uuid('id').defaultRandom().primaryKey(),
  supplierId: uuid('supplier_id').notNull(),
  userId: text('user_id').notNull(),
  businessRegistrationRef: text('business_registration_ref').notNull().default(''),
  supportingNotes: text('supporting_notes').notNull().default(''),
  status: text('status').notNull().default('Pending review'),
  reviewedBy: text('reviewed_by').notNull().default(''),
  reviewNotes: text('review_notes').notNull().default(''),
  reviewedAt: timestamp('reviewed_at', { withTimezone: true }),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const marketplaceFavorites = pgTable(
  'marketplace_favorites',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    targetType: text('target_type').notNull().default('listing'),
    targetId: text('target_id').notNull(),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_mkt_fav_unique').on(t.userId, t.targetType, t.targetId)]
);

export const marketplaceReviews = pgTable('marketplace_reviews', {
  id: uuid('id').defaultRandom().primaryKey(),
  reviewerId: text('reviewer_id').notNull(),
  reviewerName: text('reviewer_name').notNull().default('Member'),
  targetUserId: text('target_user_id').notNull(),
  listingId: uuid('listing_id'),
  orderId: uuid('order_id'),
  rating: integer('rating').notNull(),
  comment: text('comment').notNull().default(''),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const marketplaceReports = pgTable(
  'marketplace_reports',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    reporterId: text('reporter_id').notNull(),
    targetType: text('target_type').notNull(),
    targetId: text('target_id').notNull(),
    reason: text('reason').notNull(),
    details: text('details').notNull().default(''),
    status: text('status').notNull().default('Pending review'),
    resolutionNotes: text('resolution_notes').notNull().default(''),
    resolvedBy: text('resolved_by').notNull().default(''),
    resolvedAt: timestamp('resolved_at', { withTimezone: true }),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_reports_status').on(t.status, t.createdAt)]
);

export const marketplaceOrders = pgTable(
  'marketplace_orders',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    buyerId: text('buyer_id').notNull(),
    sellerId: text('seller_id').notNull(),
    buyerName: text('buyer_name').notNull().default('Buyer'),
    sellerName: text('seller_name').notNull().default('Seller'),
    listingId: uuid('listing_id'),
    inquiryId: uuid('inquiry_id'),
    productTitle: text('product_title').notNull(),
    quantity: doublePrecision('quantity').notNull(),
    unit: text('unit').notNull().default('kg'),
    agreedUnitPrice: doublePrecision('agreed_unit_price').notNull(),
    currency: text('currency').notNull().default('KES'),
    totalAmount: doublePrecision('total_amount').notNull(),
    deliveryArrangement: text('delivery_arrangement').notNull().default('Agreed directly between parties'),
    transactionDate: timestamp('transaction_date', { withTimezone: true }).notNull().defaultNow(),
    orderStatus: text('order_status').notNull().default('Agreement reached'),
    paymentStatus: text('payment_status').notNull().default('unverified_manual_record'),
    paymentProviderRef: text('payment_provider_ref').notNull().default(''),
    notes: text('notes').notNull().default(''),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_orders_buyer_seller').on(t.buyerId, t.sellerId, t.updatedAt)]
);

export const marketplaceOrderEvents = pgTable('marketplace_order_events', {
  id: uuid('id').defaultRandom().primaryKey(),
  orderId: uuid('order_id').notNull(),
  actorUserId: text('actor_user_id').notNull(),
  orderStatus: text('order_status').notNull(),
  note: text('note').notNull().default(''),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const marketPriceSources = pgTable('market_price_sources', {
  id: uuid('id').defaultRandom().primaryKey(),
  sourceKey: text('source_key').notNull(),
  sourceName: text('source_name').notNull(),
  sourceType: text('source_type').notNull().default('external_api'),
  endpointUrl: text('endpoint_url').notNull().default(''),
  isConfigured: boolean('is_configured').notNull().default(false),
  lastCheckedAt: timestamp('last_checked_at', { withTimezone: true }),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const marketPriceRecords = pgTable(
  'market_price_records',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    sourceId: uuid('source_id'),
    submittedBy: text('submitted_by').notNull().default('system'),
    product: text('product').notNull(),
    category: text('category').notNull().default('Crop'),
    country: text('country').notNull().default('Kenya'),
    region: text('region').notNull().default('Nairobi'),
    marketName: text('market_name').notNull(),
    wholesalePrice: doublePrecision('wholesale_price'),
    retailPrice: doublePrecision('retail_price'),
    currency: text('currency').notNull().default('KES'),
    unit: text('unit').notNull().default('kg'),
    trend: text('trend').notNull().default('STABLE'),
    observedDate: text('observed_date').notNull(),
    sourceLabel: text('source_label').notNull().default('Community Submitted (Unverified)'),
    verificationStatus: text('verification_status').notNull().default('community_submitted_unverified'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_mkt_price_records_filter').on(t.country, t.region, t.product, t.observedDate)]
);

export const marketplaceNotifications = pgTable(
  'marketplace_notifications',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    category: text('category').notNull(),
    title: text('title').notNull(),
    message: text('message').notNull(),
    targetType: text('target_type').notNull().default(''),
    targetId: text('target_id').notNull().default(''),
    dedupeKey: text('dedupe_key').notNull(),
    isRead: boolean('is_read').notNull().default(false),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_mkt_notif_dedupe').on(t.userId, t.dedupeKey)]
);

export const marketplaceModerationLogs = pgTable('marketplace_moderation_logs', {
  id: bigserial('id', { mode: 'number' }).primaryKey(),
  adminUserId: text('admin_user_id').notNull(),
  action: text('action').notNull(),
  targetTable: text('target_table').notNull(),
  targetId: text('target_id').notNull(),
  decision: text('decision').notNull(),
  reason: text('reason').notNull().default(''),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

// =========================================================
// Prompt 10: AgriSmart AI Learning Academy (25 Tables)
// =========================================================

export const academyCategories = pgTable('academy_categories', {
  slug: text('slug').primaryKey(),
  name: text('name').notNull(),
  description: text('description').notNull().default(''),
  iconName: text('icon_name').notNull().default('school'),
  sortOrder: integer('sort_order').notNull().default(10),
  isActive: boolean('is_active').notNull().default(true),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyInstructors = pgTable('academy_instructors', {
  id: uuid('id').defaultRandom().primaryKey(),
  userId: text('user_id').unique(),
  displayName: text('display_name').notNull(),
  specialization: text('specialization').notNull().default('General Agronomy'),
  credentials: text('credentials').notNull().default(''),
  bio: text('bio').notNull().default(''),
  organization: text('organization').notNull().default(''),
  isVerified: boolean('is_verified').notNull().default(false),
  verifiedBy: text('verified_by').notNull().default(''),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyCourses = pgTable(
  'academy_courses',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    slug: text('slug').notNull().unique(),
    title: text('title').notNull(),
    description: text('description').notNull().default(''),
    categorySlug: text('category_slug').notNull(),
    difficultyLevel: text('difficulty_level').notNull().default('Beginner'),
    objectivesJson: jsonb('objectives_json').$type<string[]>().notNull().default([]),
    estimatedDurationMinutes: integer('estimated_duration_minutes').notNull().default(30),
    instructorId: uuid('instructor_id'),
    authorUserId: text('author_user_id').notNull().default('system'),
    authorName: text('author_name').notNull().default('AgriSmart Curriculum Team'),
    thumbnailUrlOrKey: text('thumbnail_url_or_key').notNull().default(''),
    passingScorePct: integer('passing_score_pct').notNull().default(70),
    isFeatured: boolean('is_featured').notNull().default(false),
    publicationStatus: text('publication_status').notNull().default('Draft'),
    aiAssistedDraft: boolean('ai_assisted_draft').notNull().default(false),
    certificateTemplateKey: text('certificate_template_key').notNull().default('standard_platform_completion'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_acad_courses_status_cat').on(t.publicationStatus, t.categorySlug, t.difficultyLevel)]
);

export const academyModules = pgTable('academy_modules', {
  id: uuid('id').defaultRandom().primaryKey(),
  courseId: uuid('course_id').notNull(),
  title: text('title').notNull(),
  description: text('description').notNull().default(''),
  sortOrder: integer('sort_order').notNull().default(1),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyLessons = pgTable(
  'academy_lessons',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    courseId: uuid('course_id').notNull(),
    moduleId: uuid('module_id'),
    slug: text('slug').notNull(),
    title: text('title').notNull(),
    summary: text('summary').notNull().default(''),
    writtenContent: text('written_content').notNull().default(''),
    stepsJson: jsonb('steps_json').$type<string[]>().notNull().default([]),
    practicalExamplesJson: jsonb('practical_examples_json').$type<string[]>().notNull().default([]),
    tablesJson: jsonb('tables_json').$type<Array<Record<string, unknown>>>().notNull().default([]),
    diagramSpec: text('diagram_spec').notNull().default(''),
    keyPointsJson: jsonb('key_points_json').$type<string[]>().notNull().default([]),
    reviewQuestionsJson: jsonb('review_questions_json').$type<string[]>().notNull().default([]),
    furtherReadingJson: jsonb('further_reading_json').$type<string[]>().notNull().default([]),
    durationMinutes: integer('duration_minutes').notNull().default(10),
    sortOrder: integer('sort_order').notNull().default(1),
    publicationStatus: text('publication_status').notNull().default('Draft'),
    aiAssistedDraft: boolean('ai_assisted_draft').notNull().default(false),
    authorUserId: text('author_user_id').notNull().default('system'),
    reviewerUserId: text('reviewer_user_id').notNull().default(''),
    reviewedAt: timestamp('reviewed_at', { withTimezone: true }),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_acad_lessons_course').on(t.courseId, t.sortOrder)]
);

export const academyLessonMedia = pgTable('academy_lesson_media', {
  id: uuid('id').defaultRandom().primaryKey(),
  lessonId: uuid('lesson_id').notNull(),
  mediaType: text('media_type').notNull(),
  title: text('title').notNull(),
  urlOrKey: text('url_or_key').notNull().default(''),
  licenseAttribution: text('license_attribution').notNull().default('Original AgriSmart Educational Media'),
  captionText: text('caption_text').notNull().default(''),
  transcriptText: text('transcript_text').notNull().default(''),
  durationSeconds: integer('duration_seconds').notNull().default(0),
  sortOrder: integer('sort_order').notNull().default(1),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyReferences = pgTable(
  'academy_references',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    courseId: uuid('course_id'),
    lessonId: uuid('lesson_id'),
    referenceTitle: text('reference_title').notNull(),
    sourceOrganization: text('source_organization').notNull(),
    sourceUrl: text('source_url').notNull().default(''),
    publicationDate: text('publication_date').notNull().default(''),
    reviewDate: text('review_date').notNull().default(''),
    author: text('author').notNull().default(''),
    reviewer: text('reviewer').notNull().default(''),
    verificationStatus: text('verification_status').notNull().default('Pending review'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_acad_refs_course_lesson').on(t.courseId, t.lessonId)]
);

export const academyEnrollments = pgTable(
  'academy_enrollments',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    courseId: uuid('course_id').notNull(),
    status: text('status').notNull().default('active'),
    lastLessonId: uuid('last_lesson_id'),
    progressPct: integer('progress_pct').notNull().default(0),
    learningMinutesRecorded: integer('learning_minutes_recorded').notNull().default(0),
    enrolledAt: timestamp('enrolled_at', { withTimezone: true }).notNull().defaultNow(),
    lastActivityAt: timestamp('last_activity_at', { withTimezone: true }).notNull().defaultNow(),
    completedAt: timestamp('completed_at', { withTimezone: true }),
  },
  (t) => [uniqueIndex('academy_enrollments_user_course_idx').on(t.userId, t.courseId)]
);

export const academyLessonProgress = pgTable(
  'academy_lesson_progress',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    courseId: uuid('course_id').notNull(),
    lessonId: uuid('lesson_id').notNull(),
    isCompleted: boolean('is_completed').notNull().default(false),
    isSaved: boolean('is_saved').notNull().default(false),
    timeSpentSeconds: integer('time_spent_seconds').notNull().default(0),
    lastViewedAt: timestamp('last_viewed_at', { withTimezone: true }).notNull().defaultNow(),
    completedAt: timestamp('completed_at', { withTimezone: true }),
  },
  (t) => [uniqueIndex('academy_lesson_progress_user_lesson_idx').on(t.userId, t.lessonId)]
);

export const academyLearningPaths = pgTable('academy_learning_paths', {
  id: uuid('id').defaultRandom().primaryKey(),
  slug: text('slug').notNull().unique(),
  title: text('title').notNull(),
  description: text('description').notNull().default(''),
  targetLevel: text('target_level').notNull().default('Beginner'),
  interestTag: text('interest_tag').notNull().default('Crop Farming'),
  isCustom: boolean('is_custom').notNull().default(false),
  createdByUserId: text('created_by_user_id').notNull().default('system'),
  isActive: boolean('is_active').notNull().default(true),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyLearningPathCourses = pgTable(
  'academy_learning_path_courses',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    pathId: uuid('path_id').notNull(),
    courseId: uuid('course_id').notNull(),
    sortOrder: integer('sort_order').notNull().default(1),
  },
  (t) => [uniqueIndex('academy_path_courses_unique_idx').on(t.pathId, t.courseId)]
);

export const academyQuizzes = pgTable('academy_quizzes', {
  id: uuid('id').defaultRandom().primaryKey(),
  courseId: uuid('course_id').notNull(),
  lessonId: uuid('lesson_id'),
  title: text('title').notNull(),
  description: text('description').notNull().default(''),
  passingScorePct: integer('passing_score_pct').notNull().default(70),
  maxAttempts: integer('max_attempts').notNull().default(5),
  randomizeQuestions: boolean('randomize_questions').notNull().default(true),
  timeLimitMinutes: integer('time_limit_minutes').notNull().default(0),
  publicationStatus: text('publication_status').notNull().default('Draft'),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyQuizQuestions = pgTable('academy_quiz_questions', {
  id: uuid('id').defaultRandom().primaryKey(),
  quizId: uuid('quiz_id').notNull(),
  questionType: text('question_type').notNull(),
  prompt: text('prompt').notNull(),
  explanation: text('explanation').notNull().default(''),
  acceptedAnswerText: text('accepted_answer_text').notNull().default(''),
  recommendedLessonId: uuid('recommended_lesson_id'),
  points: integer('points').notNull().default(1),
  sortOrder: integer('sort_order').notNull().default(1),
});

export const academyQuizOptions = pgTable('academy_quiz_options', {
  id: uuid('id').defaultRandom().primaryKey(),
  questionId: uuid('question_id').notNull(),
  optionLabel: text('option_label').notNull(),
  matchPairKey: text('match_pair_key').notNull().default(''),
  isCorrect: boolean('is_correct').notNull().default(false),
  sortOrder: integer('sort_order').notNull().default(1),
});

export const academyQuizAttempts = pgTable(
  'academy_quiz_attempts',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    quizId: uuid('quiz_id').notNull(),
    userId: text('user_id').notNull(),
    scorePct: integer('score_pct').notNull().default(0),
    pointsEarned: integer('points_earned').notNull().default(0),
    pointsTotal: integer('points_total').notNull().default(0),
    passed: boolean('passed').notNull().default(false),
    feedbackJson: jsonb('feedback_json').$type<Array<Record<string, unknown>>>().notNull().default([]),
    submittedAt: timestamp('submitted_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_acad_quiz_attempts_user').on(t.userId, t.quizId, t.submittedAt)]
);

export const academyQuizAnswers = pgTable('academy_quiz_answers', {
  id: uuid('id').defaultRandom().primaryKey(),
  attemptId: uuid('attempt_id').notNull(),
  questionId: uuid('question_id').notNull(),
  selectedOptionIdsJson: jsonb('selected_option_ids_json').$type<string[]>().notNull().default([]),
  textAnswer: text('text_answer').notNull().default(''),
  matchingPairsJson: jsonb('matching_pairs_json').$type<Record<string, string>>().notNull().default({}),
  isCorrect: boolean('is_correct').notNull().default(false),
  explanationShown: text('explanation_shown').notNull().default(''),
});

export const academyAchievements = pgTable('academy_achievements', {
  code: text('code').primaryKey(),
  title: text('title').notNull(),
  description: text('description').notNull(),
  badgeIcon: text('badge_icon').notNull().default('workspace_premium'),
  criteriaJson: jsonb('criteria_json').$type<Record<string, unknown>>().notNull().default({}),
  createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyUserAchievements = pgTable(
  'academy_user_achievements',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    achievementCode: text('achievement_code').notNull(),
    earnedAt: timestamp('earned_at', { withTimezone: true }).notNull().defaultNow(),
    metadataJson: jsonb('metadata_json').$type<Record<string, unknown>>().notNull().default({}),
  },
  (t) => [uniqueIndex('academy_user_ach_unique_idx').on(t.userId, t.achievementCode)]
);

export const academyCertificates = pgTable(
  'academy_certificates',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    certificateRef: text('certificate_ref').notNull().unique(),
    userId: text('user_id').notNull(),
    learnerDisplayName: text('learner_display_name').notNull(),
    courseId: uuid('course_id').notNull(),
    courseTitle: text('course_title').notNull(),
    completionDate: text('completion_date').notNull(),
    issuingPlatform: text('issuing_platform').notNull().default('AgriSmart AI Learning Academy'),
    templateKey: text('template_key').notNull().default('standard_platform_completion'),
    status: text('status').notNull().default('issued'),
    revokedReason: text('revoked_reason').notNull().default(''),
    issuedBy: text('issued_by').notNull().default('system_verified_completion'),
    verificationUrl: text('verification_url').notNull().default(''),
    issuedAt: timestamp('issued_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('academy_cert_user_course_idx').on(t.userId, t.courseId)]
);

export const academyCertificateVerification = pgTable('academy_certificate_verification', {
  certificateRef: text('certificate_ref').primaryKey(),
  certificateId: uuid('certificate_id').notNull(),
  learnerDisplayName: text('learner_display_name').notNull(),
  courseTitle: text('course_title').notNull(),
  completionDate: text('completion_date').notNull(),
  issuingPlatform: text('issuing_platform').notNull().default('AgriSmart AI Learning Academy'),
  status: text('status').notNull().default('issued'),
  verificationCode: text('verification_code').notNull(),
  updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyDiscussions = pgTable(
  'academy_discussions',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    courseId: uuid('course_id'),
    lessonId: uuid('lesson_id'),
    userId: text('user_id').notNull(),
    authorDisplayName: text('author_display_name').notNull().default('Learner'),
    groupName: text('group_name').notNull().default('General Agronomy Learners'),
    title: text('title').notNull(),
    body: text('body').notNull(),
    isResolved: boolean('is_resolved').notNull().default(false),
    isHidden: boolean('is_hidden').notNull().default(false),
    reportCount: integer('report_count').notNull().default(0),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_acad_discussions_course').on(t.courseId, t.isHidden, t.createdAt)]
);

export const academyComments = pgTable(
  'academy_comments',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    discussionId: uuid('discussion_id').notNull(),
    userId: text('user_id').notNull(),
    authorDisplayName: text('author_display_name').notNull().default('Learner'),
    isInstructorReply: boolean('is_instructor_reply').notNull().default(false),
    body: text('body').notNull(),
    isHelpful: boolean('is_helpful').notNull().default(false),
    isHidden: boolean('is_hidden').notNull().default(false),
    reportCount: integer('report_count').notNull().default(0),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [index('idx_acad_comments_disc').on(t.discussionId, t.isHidden, t.createdAt)]
);

export const academyContentReviews = pgTable('academy_content_reviews', {
  id: uuid('id').defaultRandom().primaryKey(),
  targetType: text('target_type').notNull(),
  targetId: text('target_id').notNull(),
  reviewerId: text('reviewer_id').notNull(),
  status: text('status').notNull(),
  reviewNotes: text('review_notes').notNull().default(''),
  reviewedAt: timestamp('reviewed_at', { withTimezone: true }).notNull().defaultNow(),
});

export const academyTranslations = pgTable(
  'academy_translations',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    targetType: text('target_type').notNull(),
    targetId: uuid('target_id').notNull(),
    languageCode: text('language_code').notNull(),
    translatedTitle: text('translated_title').notNull(),
    translatedSummary: text('translated_summary').notNull().default(''),
    translatedBody: text('translated_body').notNull().default(''),
    technicalTermsVerified: boolean('technical_terms_verified').notNull().default(false),
    translatorNotes: text('translator_notes').notNull().default(''),
    status: text('status').notNull().default('Pending review'),
    updatedAt: timestamp('updated_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('academy_translations_unique_idx').on(t.targetType, t.targetId, t.languageCode)]
);

export const academyNotifications = pgTable(
  'academy_notifications',
  {
    id: uuid('id').defaultRandom().primaryKey(),
    userId: text('user_id').notNull(),
    category: text('category').notNull(),
    title: text('title').notNull(),
    message: text('message').notNull(),
    targetCourseId: uuid('target_course_id'),
    dedupeKey: text('dedupe_key').notNull(),
    isRead: boolean('is_read').notNull().default(false),
    channel: text('channel').notNull().default('in_app'),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [uniqueIndex('idx_acad_notif_dedupe').on(t.userId, t.dedupeKey)]
);
