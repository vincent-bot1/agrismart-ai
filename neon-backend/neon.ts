import { defineConfig } from '@neon/config/v1';

/**
 * Neon Infrastructure-as-Code for AgriSmart AI
 * Org ID: org-fragrant-fog-32445913
 * Project ID: bold-night-95911139
 * Branch: production
 */
export default defineConfig({
  buckets: {
    'crop-photos': {},
    'public-assets': { access: 'public_read' },
  },
  aiGateway: {
    enabled: true,
  },
});
