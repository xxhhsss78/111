/**
 * Dragon Focus 2.2 - Cloudflare Worker proxy example.
 * Configure Worker secrets/vars:
 *   API_KEY (secret), API_BASE_URL (e.g. https://api.deepseek.com), MODEL (e.g. deepseek-flash)
 * Android sends POST /chat { messages:[{role,content}], persona:"..." }
 * Worker returns { reply:"..." }. Never put API_KEY in the Android app or GitHub source.
 */
export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type",
    };
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });
    const url = new URL(request.url);
    if (url.pathname !== "/chat" || request.method !== "POST") {
      return Response.json({ error: "Not found" }, { status: 404, headers: cors });
    }
    if (!env.API_KEY || !env.API_BASE_URL || !env.MODEL) {
      return Response.json({ error: "Server is not configured" }, { status: 503, headers: cors });
    }
    try {
      const input = await request.json();
      const messages = Array.isArray(input.messages) ? input.messages.slice(-20) : [];
      const system = typeof input.persona === "string" ? input.persona : "你是一个温柔、尊重用户的中文聊天助手。";
      const upstream = await fetch(`${env.API_BASE_URL.replace(/\/$/, "")}/chat/completions`, {
        method: "POST",
        headers: { "Authorization": `Bearer ${env.API_KEY}`, "Content-Type": "application/json" },
        body: JSON.stringify({ model: env.MODEL, messages: [{ role: "system", content: system }, ...messages], temperature: 0.8, max_tokens: 700 }),
      });
      const data = await upstream.json();
      if (!upstream.ok) return Response.json({ error: "Model provider request failed", detail: data.error?.message || upstream.statusText }, { status: 502, headers: cors });
      const reply = data.choices?.[0]?.message?.content;
      if (typeof reply !== "string" || !reply.trim()) return Response.json({ error: "Empty model response" }, { status: 502, headers: cors });
      return Response.json({ reply }, { headers: { ...cors, "Cache-Control": "no-store" } });
    } catch (error) {
      return Response.json({ error: "Bad request or upstream failure" }, { status: 400, headers: cors });
    }
  }
};
