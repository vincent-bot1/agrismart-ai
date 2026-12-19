import { defineConfig } from '@neon/config/v1';

/**
 * Neon Infrastructure-as-Code for AgriSmart AI
 * Org ID: org-fragrant-fog-32445913
 * Project ID: fancy-recipe-13321783 (AgriSmart-Ai)
 * Branch: main (br-polished-wind-aqqwfh34)
 */
export default defineConfig({
  buckets: {
    'crop-photos': {},
    'public-assets': { access: 'public_read' },
  },
  aiGateway: {
    enabled: true,
  },
  functions: {
    'farm-alerts-scheduler': {
      name: 'Farm Alerts Scheduler',
      source: './functions/farm-alerts-scheduler/index.ts',
    },
    'crop-photos-processor': {
      name: 'Crop Photos Processor',
      source: './functions/crop-photos-processor/index.ts',
    },
  },
  triggers: {
    'farm-alerts-every-6h': {
      type: 'schedule',
      function: 'farm-alerts-scheduler',
      cron: '0 */6 * * *',
    },
    'crop-photos-uploaded': {
      type: 'storage_object_created',
      function: 'crop-photos-processor',
      bucket: 'crop-photos',
    },
  },
});
