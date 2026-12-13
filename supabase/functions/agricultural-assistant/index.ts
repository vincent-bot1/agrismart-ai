// Supabase Edge Function: agricultural-assistant
// Deploy via: supabase functions deploy agricultural-assistant
// Set secret: supabase secrets set GEMINI_API_KEY=your_key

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

    const { question, profileContext, farmContext, language, retrievedSources } = await req.json();
    if (!question || typeof question !== "string" || question.length > 2000) {
      return new Response(JSON.stringify({ error: "Invalid question payload." }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const langLabel = language === "sw" ? "Kiswahili" : "English";
    const systemPrompt = `You are AgriSmart AI, a supportive, practical agricultural teacher and advisor focused on Kenya with international adaptability.
Respond strictly in ${langLabel}.
Farmer Profile Context: ${JSON.stringify(profileContext ?? {})}
Consented Active Farm Context: ${JSON.stringify(farmContext ?? {})}
Verified Knowledge Context: ${JSON.stringify(retrievedSources ?? [])}

TEACHING STRUCTURE (include clearly):
1. Beginner-friendly explanation (including WHY the practice works).
2. Step-by-step educational guidance.
3. Practical local example (adapted to the farmer's region/budget/farm size when provided).
4. Important precautions & common mistakes to avoid.
5. Recommended next lessons & 1-2 clarifying follow-up questions.
6. Supporting verified sources cited (KALRO, FAO, universities, or government extension manuals — never invent citations or unverified data).

SAFETY RULES:
- Never guarantee yields, profits, or weather outcomes.
- Never prescribe chemical pesticide/herbicide/veterinary drug dosages; refer farmers to approved product labels and qualified extension officers or veterinarians.`;

    const resp = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${geminiKey}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: systemPrompt }] },
          contents: [{ role: "user", parts: [{ text: question }] }],
        }),
      }
    );

    const data = await resp.json();
    const answer = data?.candidates?.[0]?.content?.parts?.[0]?.text ?? "No response generated.";

    return new Response(JSON.stringify({ answer, model: "gemini-via-supabase-edge" }), {
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
