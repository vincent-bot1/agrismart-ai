// Supabase Edge Function: crop-image-analysis
// Deploy via: supabase functions deploy crop-image-analysis

import { serve } from "https://deno.land/std@0.224.0/http/server.ts";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const geminiKey = Deno.env.get("GEMINI_API_KEY");
    if (!geminiKey) {
      return new Response(JSON.stringify({ error: "Server GEMINI_API_KEY secret is not configured." }), {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const {
      cropName,
      symptomNotes,
      symptomStarted,
      wateringInfo,
      recentActivities,
      imageBase64,
      mimeType,
      language
    } = await req.json();

    const parts: Array<Record<string, unknown>> = [
      {
        text: `Analyze this crop problem report. Language: ${language === "sw" ? "Kiswahili" : "English"}.
Crop selected: ${cropName || "Unknown crop"}
Visible symptoms described: ${symptomNotes || "None"}
When symptoms started: ${symptomStarted || "Not specified"}
Watering / rainfall pattern: ${wateringInfo || "Not specified"}
Recent farm activities: ${recentActivities || "Not specified"}

Return strict JSON with keys:
- cropIdentification (string)
- possibleIssue (string)
- confidenceLabel (string, must explicitly state image-only uncertainty)
- uncertaintyLevel (string)
- visibleSymptoms (string)
- alternativeExplanations (string[] — possible causes & nutrient/environmental alternatives)
- clarifyingQuestions (string[] — additional information needed)
- safeNextSteps (string[] — preventive measures & safe management education)
- whenToContactExpert (string)

SAFETY RULES:
- Never claim an image-based assessment is a confirmed laboratory diagnosis.
- Never invent pesticide dosages or chemical mixing instructions.`
      }
    ];
    if (imageBase64) {
      parts.push({ inlineData: { mimeType: mimeType || "image/jpeg", data: imageBase64 } });
    }

    const resp = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${geminiKey}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ role: "user", parts }],
          generationConfig: { responseMimeType: "application/json" }
        }),
      }
    );

    const data = await resp.json();
    const rawText = data?.candidates?.[0]?.content?.parts?.[0]?.text ?? "{}";
    let parsed: Record<string, unknown> = {};
    try {
      parsed = JSON.parse(rawText);
    } catch {
      parsed = {
        cropIdentification: cropName || "Crop sample",
        possibleIssue: "Visual Inspection Summary",
        confidenceLabel: "Gemini Vision (Uncertain — Not a Laboratory Diagnosis)",
        uncertaintyLevel: "High Uncertainty — Field or Lab Confirmation Needed",
        visibleSymptoms: rawText,
        alternativeExplanations: [],
        clarifyingQuestions: [],
        safeNextSteps: ["Scout neighboring plants and consult a local extension officer."],
        whenToContactExpert: "Seek local agronomy verification before chemical treatment."
      };
    }
    return new Response(JSON.stringify(parsed), {
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
