import type { VercelRequest, VercelResponse } from '@vercel/node';
import { getSql } from '../lib/db.js';
import { checkRateLimit, clampString, getClientIp, resolveAuthContext } from '../lib/security.js';

interface GeoResult {
  name: string;
  country: string;
  admin1?: string;
  latitude: number;
  longitude: number;
  elevation?: number;
}

interface RiskAlert {
  alertType: string;
  severity: 'low' | 'moderate' | 'high';
  title: string;
  guidance: string;
  uncertaintyNote: string;
}

function analyzeWeatherHazards(
  tempC: number,
  humidity: number,
  windKmh: number,
  daily: Array<{
    date: string;
    minTempC: number;
    maxTempC: number;
    rainMm: number;
    probPct: number;
    windMaxKmh: number;
    isHistorical: boolean;
  }>
): RiskAlert[] {
  const futureDays = daily.filter((d) => !d.isHistorical);
  const pastDays = daily.filter((d) => d.isHistorical);
  const next7Rain = futureDays.slice(0, 7).reduce((acc, d) => acc + d.rainMm, 0);
  const past7Rain = pastDays.reduce((acc, d) => acc + d.rainMm, 0);
  const maxDayRain = Math.max(0, ...futureDays.slice(0, 7).map((d) => d.rainMm));
  const maxTemp = Math.max(tempC, ...futureDays.slice(0, 7).map((d) => d.maxTempC));
  const minTemp = Math.min(tempC, ...futureDays.slice(0, 7).map((d) => d.minTempC));
  const maxWind = Math.max(windKmh, ...futureDays.slice(0, 7).map((d) => d.windMaxKmh));

  const alerts: RiskAlert[] = [];
  const baseUncertainty =
    'Forecasts carry inherent meteorological uncertainty, especially past Day 5; verify local rain gauges before major input spend.';

  if (next7Rain < 5 && past7Rain < 10) {
    alerts.push({
      alertType: 'drought_dry_spell',
      severity: maxTemp >= 31 ? 'high' : 'moderate',
      title: 'Prolonged Dry Spell / Soil Moisture Stress',
      guidance:
        'Prioritize dry organic mulching (5–8 cm), root-zone drip irrigation early morning or dusk, reduce deep tillage, and shade livestock water troughs.',
      uncertaintyNote: baseUncertainty,
    });
  }

  if (next7Rain >= 75 || maxDayRain >= 35) {
    alerts.push({
      alertType: 'excess_rain_flood',
      severity: maxDayRain >= 50 ? 'high' : 'moderate',
      title: 'Excess Rainfall / Waterlogging & Flood Risk',
      guidance:
        'Open contour drainage trenches, raise vegetable beds, harvest mature crops promptly, and avoid spraying before heavy rain.',
      uncertaintyNote: baseUncertainty,
    });
  }

  if (maxTemp >= 33) {
    alerts.push({
      alertType: 'heat_stress',
      severity: maxTemp >= 37 ? 'high' : 'moderate',
      title: 'Crop & Livestock Heat Stress Indicator',
      guidance:
        'Provide clean cool drinking water and shade for cattle/poultry, avoid midday transplanting, and irrigate high-value greens lightly before sunrise.',
      uncertaintyNote: baseUncertainty,
    });
  }

  if (minTemp <= 4) {
    alerts.push({
      alertType: 'frost_risk',
      severity: minTemp <= 1 ? 'high' : 'moderate',
      title: 'Nighttime Frost / Cold Injury Risk',
      guidance:
        'Cover sensitive nurseries and tender vegetables overnight, keep soil moist before cold nights (wet soil retains heat better), and avoid late nitrogen flushes.',
      uncertaintyNote: baseUncertainty,
    });
  }

  if (maxWind >= 38) {
    alerts.push({
      alertType: 'strong_wind',
      severity: maxWind >= 55 ? 'high' : 'moderate',
      title: 'Strong Wind & Lodging Risk',
      guidance:
        'Stake tomatoes, bananas, and passion fruit trellises, inspect greenhouse polythene tension, and postpone foliar spraying to prevent drift.',
      uncertaintyNote: baseUncertainty,
    });
  }

  if (humidity >= 82 && next7Rain >= 20) {
    alerts.push({
      alertType: 'unusual_pattern',
      severity: 'moderate',
      title: 'High Fungal Blight Moisture Window',
      guidance:
        'High relative humidity plus sustained wet foliage favors early/late blight; inspect leaf undersides and prune dense lower canopies.',
      uncertaintyNote: baseUncertainty,
    });
  }

  return alerts;
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const ip = getClientIp(req);
  const rl = await checkRateLimit(`weather:${ip}`, 90, 60);
  if (!rl.allowed) {
    return res.status(429).json({ error: 'Weather rate limit exceeded. Please try again shortly.' });
  }

  const sql = getSql();
  const mode = clampString(req.query.mode, 32, 'forecast');

  // Geocoding search endpoint
  if (mode === 'geocode') {
    const q = clampString(req.query.q, 100);
    if (q.length < 2) {
      return res.status(400).json({ error: 'Query parameter q must be at least 2 characters.' });
    }
    const geoProviderRows = await sql`SELECT enabled FROM data_providers WHERE provider_key = 'open_meteo_geo' LIMIT 1`.catch(() => []);
    if (geoProviderRows.length > 0 && geoProviderRows[0]?.enabled === false) {
      return res.status(503).json({ error: 'Geocoding provider is disabled by administrator.' });
    }
    try {
      const geoResp = await fetch(
        `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(q)}&count=8&language=en&format=json`
      );
      if (!geoResp.ok) {
        return res.status(502).json({ error: `Open-Meteo Geocoding returned ${geoResp.status}` });
      }
      const geoData = (await geoResp.json()) as { results?: GeoResult[] };
      await sql`UPDATE data_providers SET last_sync_at = NOW(), last_status = 'ok' WHERE provider_key = 'open_meteo_geo'`.catch(() => undefined);
      return res.status(200).json({
        provider: 'Open-Meteo Geocoding & Elevation',
        results: (geoData.results || []).map((r) => ({
          name: r.name,
          country: r.country,
          region: r.admin1 || r.name,
          latitude: r.latitude,
          longitude: r.longitude,
          elevationM: r.elevation ?? null,
        })),
      });
    } catch (err) {
      return res.status(502).json({
        error: err instanceof Error ? err.message : 'Unable to reach geocoding provider.',
      });
    }
  }

  // Forecast + Past Observations + Risk Analysis
  const providerRows = await sql`SELECT enabled FROM data_providers WHERE provider_key = 'open_meteo' LIMIT 1`.catch(() => []);
  if (providerRows.length > 0 && providerRows[0]?.enabled === false) {
    return res.status(503).json({ error: 'Live weather provider is currently disabled by administrator.' });
  }

  let lat = Number(req.query.lat);
  let lon = Number(req.query.lon);
  let region = clampString(req.query.region, 80, 'Nakuru');
  let country = clampString(req.query.country, 80, 'Kenya');
  const days = Math.min(16, Math.max(7, Number(req.query.days) || 14));

  if (!Number.isFinite(lat) || !Number.isFinite(lon)) {
    const geoResp = await fetch(
      `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(region)}&count=1&language=en&format=json`
    ).catch(() => null);
    if (geoResp?.ok) {
      const geoJson = (await geoResp.json()) as { results?: GeoResult[] };
      const first = geoJson.results?.[0];
      if (first) {
        lat = first.latitude;
        lon = first.longitude;
        region = first.name || region;
        country = first.country || country;
      }
    }
  }

  if (!Number.isFinite(lat) || !Number.isFinite(lon)) {
    return res.status(400).json({
      error: 'Valid coordinates or searchable town/region name required. Weather data is never fabricated.',
    });
  }

  try {
    const forecastUrl =
      `https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}` +
      `&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,wind_direction_10m,cloud_cover,weather_code` +
      `&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,precipitation_probability_max,wind_speed_10m_max` +
      `&past_days=7&forecast_days=${days}&timezone=auto`;

    const resp = await fetch(forecastUrl);
    if (!resp.ok) {
      await sql`UPDATE data_providers SET last_status = ${`http_${resp.status}`} WHERE provider_key = 'open_meteo'`.catch(() => undefined);
      return res.status(502).json({ error: `Open-Meteo returned HTTP ${resp.status}` });
    }

    const payload = (await resp.json()) as {
      latitude: number;
      longitude: number;
      elevation?: number;
      current?: {
        time: string;
        temperature_2m: number;
        relative_humidity_2m: number;
        precipitation: number;
        wind_speed_10m: number;
        wind_direction_10m?: number;
        cloud_cover?: number;
        weather_code: number;
      };
      daily?: {
        time: string[];
        temperature_2m_max: number[];
        temperature_2m_min: number[];
        precipitation_sum: number[];
        precipitation_probability_max?: number[];
        wind_speed_10m_max?: number[];
      };
    };

    const current = payload.current;
    if (!current) {
      return res.status(502).json({ error: 'Weather provider returned empty current conditions.' });
    }

    const todayDate = current.time.slice(0, 10);
    const times = payload.daily?.time || [];
    const dailyCombined = times.map((d, idx) => ({
      date: d,
      minTempC: Number(payload.daily?.temperature_2m_min?.[idx] ?? 0),
      maxTempC: Number(payload.daily?.temperature_2m_max?.[idx] ?? 0),
      rainMm: Number(payload.daily?.precipitation_sum?.[idx] ?? 0),
      probPct: Number(payload.daily?.precipitation_probability_max?.[idx] ?? 0),
      windMaxKmh: Number(payload.daily?.wind_speed_10m_max?.[idx] ?? 0),
      isHistorical: d < todayDate,
    }));

    const hazardAlerts = analyzeWeatherHazards(
      current.temperature_2m,
      current.relative_humidity_2m,
      current.wind_speed_10m,
      dailyCombined
    );

    // Persist observation & forecast snapshot to Neon
    await sql`
      INSERT INTO weather_observations (
        country, region, latitude, longitude, elevation_m, provider_name, observation_time,
        temperature_c, humidity_pct, precipitation_mm, wind_speed_kmh, wind_direction_deg,
        cloud_cover_pct, weather_code, is_historical
      ) VALUES (
        ${country}, ${region}, ${payload.latitude}, ${payload.longitude}, ${payload.elevation ?? null},
        'Open-Meteo Live API', ${current.time}, ${current.temperature_2m}, ${current.relative_humidity_2m},
        ${current.precipitation}, ${current.wind_speed_10m}, ${current.wind_direction_10m ?? null},
        ${current.cloud_cover ?? null}, ${current.weather_code}, FALSE
      )
    `.catch(() => undefined);

    for (const day of dailyCombined.filter((d) => !d.isHistorical).slice(0, 14)) {
      await sql`
        INSERT INTO weather_forecasts (
          country, region, latitude, longitude, provider_name, forecast_date,
          temp_min_c, temp_max_c, precipitation_mm, rain_probability_pct, wind_speed_max_kmh, fetched_at
        ) VALUES (
          ${country}, ${region}, ${payload.latitude}, ${payload.longitude}, 'Open-Meteo Forecast',
          ${day.date}, ${day.minTempC}, ${day.maxTempC}, ${day.rainMm}, ${day.probPct}, ${day.windMaxKmh}, NOW()
        )
        ON CONFLICT (country, region, forecast_date) DO UPDATE SET
          temp_min_c = EXCLUDED.temp_min_c,
          temp_max_c = EXCLUDED.temp_max_c,
          precipitation_mm = EXCLUDED.precipitation_mm,
          rain_probability_pct = EXCLUDED.rain_probability_pct,
          wind_speed_max_kmh = EXCLUDED.wind_speed_max_kmh,
          fetched_at = NOW()
      `.catch(() => undefined);
    }

    const auth = await resolveAuthContext(req).catch(() => null);
    if (auth) {
      for (const al of hazardAlerts.slice(0, 3)) {
        await sql`
          INSERT INTO weather_alerts (user_id, country, region, alert_type, severity, title, guidance, uncertainty_note)
          VALUES (${auth.userId}, ${country}, ${region}, ${al.alertType}, ${al.severity}, ${al.title}, ${al.guidance}, ${al.uncertaintyNote})
        `.catch(() => undefined);
      }
    }

    await sql`
      UPDATE data_providers SET last_sync_at = NOW(), last_status = 'ok', updated_at = NOW()
      WHERE provider_key = 'open_meteo'
    `.catch(() => undefined);

    await sql`
      INSERT INTO weather_provider_logs (region, provider_name, data_classification, payload_json, status)
      VALUES (${`${region}, ${country}`}, 'Open-Meteo Live API', 'live_provider', ${JSON.stringify({ lat: payload.latitude, lon: payload.longitude, elevationM: payload.elevation, alerts: hazardAlerts.length })}::jsonb, 'ok')
    `.catch(() => undefined);

    return res.status(200).json({
      providerName: 'Open-Meteo Verified Live API',
      dataClassification: 'observed_current_plus_forecast',
      lastUpdatedIso: new Date().toISOString(),
      location: {
        country,
        region,
        latitude: payload.latitude,
        longitude: payload.longitude,
        elevationM: payload.elevation ?? null,
      },
      current: {
        observationTime: current.time,
        temperatureC: current.temperature_2m,
        humidityPct: current.relative_humidity_2m,
        precipitationMm: current.precipitation,
        windSpeedKmh: current.wind_speed_10m,
        windDirectionDeg: current.wind_direction_10m ?? 0,
        cloudCoverPct: current.cloud_cover ?? 0,
        weatherCode: current.weather_code,
      },
      historicalDaily: dailyCombined.filter((d) => d.isHistorical),
      forecastDaily: dailyCombined.filter((d) => !d.isHistorical),
      hazardAlerts,
    });
  } catch (err) {
    await sql`UPDATE data_providers SET last_status = 'error' WHERE provider_key = 'open_meteo'`.catch(() => undefined);
    return res.status(502).json({
      error: err instanceof Error ? err.message : 'Weather service unavailable. Live weather is never fabricated.',
    });
  }
}
