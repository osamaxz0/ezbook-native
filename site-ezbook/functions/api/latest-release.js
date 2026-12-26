/* Pages Function: GET /api/latest-release
 *
 * Proxies the latest GitHub Release for osamaxz0/ezbook-native so the static
 * site can show the real version / download link without calling GitHub from
 * the browser. Uses GitHub's unauthenticated API (optional GITHUB_TOKEN secret
 * raises the rate limit), falls back to the releases Atom feed if the API is
 * rate limited, and finally to a static 1.0.0 stub so the site always works.
 * Responses are cached at the edge; never throws a 500.
 */
const REPO = "osamaxz0/ezbook-native";
const FALLBACK = {
  version: "1.0.0",
  tag: "v1.0.0",
  name: "ezBookkeeping Native 1.0.0",
  html_url: `https://github.com/${REPO}/releases`,
  published_at: null,
  assets: [],
  source: "fallback",
};

function json(payload, cacheSeconds) {
  return new Response(JSON.stringify(payload), {
    status: 200,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": `public, max-age=60, s-maxage=${cacheSeconds}`,
      "access-control-allow-origin": "*",
    },
  });
}

function normalizeAsset(asset) {
  return {
    name: asset.name,
    size: asset.size,
    content_type: asset.content_type,
    browser_download_url: asset.browser_download_url,
  };
}

async function fromApi(token) {
  const headers = {
    "User-Agent": "ezbook-native-site",
    Accept: "application/vnd.github+json",
    "X-GitHub-Api-Version": "2022-11-28",
  };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`, { headers });
  if (!res.ok) return null;
  const rel = await res.json();
  const tag = String(rel.tag_name || "");
  const version = tag.replace(/^v/i, "");
  if (!version) return null;
  return {
    version,
    tag,
    name: rel.name || `ezBookkeeping Native ${version}`,
    html_url: rel.html_url || `https://github.com/${REPO}/releases`,
    published_at: rel.published_at || null,
    assets: (rel.assets || []).map(normalizeAsset),
    source: "github-api",
  };
}

/* GitHub API is rate limited per IP; the Atom feed is not. It has no asset
   list, so the button falls back to the release page. */
async function fromAtom() {
  const res = await fetch(`https://github.com/${REPO}/releases.atom`, {
    headers: { "User-Agent": "ezbook-native-site", Accept: "application/atom+xml" },
  });
  if (!res.ok) return null;
  const xml = await res.text();
  const entry = xml.match(/<entry>([\s\S]*?)<\/entry>/i);
  if (!entry) return null;
  const block = entry[1];
  const title = (block.match(/<title>([^<]+)<\/title>/i) || [])[1] || "";
  const link = (block.match(/<link[^>]+href="([^"]+)"/i) || [])[1] || "";
  const updated = (block.match(/<updated>([^<]+)<\/updated>/i) || [])[1] || null;
  // Title may be the release name ("ezBookkeeping Native 1.0.0") or a tag.
  // Prefer the tag from the release URL (/releases/tag/vX.Y.Z).
  const tagFromLink = (link.match(/\/releases\/tag\/([^/?#]+)/i) || [])[1] || "";
  const versionFromTitle = (title.match(/v?(\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?)/) || [])[1] || "";
  const tag = tagFromLink || (versionFromTitle ? `v${versionFromTitle}` : title.replace(/^Release:\s*/i, "").trim());
  const version = versionFromTitle || tag.replace(/^v/i, "");
  if (!version) return null;
  return {
    version,
    tag,
    name: title || `ezBookkeeping Native ${version}`,
    html_url: link || `https://github.com/${REPO}/releases/tag/${tag}`,
    published_at: updated,
    assets: [],
    source: "github-atom",
  };
}

export async function onRequestGet(context) {
  const { request, env } = context;
  const cache = caches.default;
  const cacheKey = new Request(new URL("/api/latest-release", request.url).toString(), { method: "GET" });
  let cached = null;
  try { cached = await cache.match(cacheKey); } catch (_) {}
  if (cached) return cached;

  let payload = null;
  try { payload = await fromApi(env && env.GITHUB_TOKEN); } catch (_) {}
  if (!payload) {
    try { payload = await fromAtom(); } catch (_) {}
  }
  if (!payload) payload = FALLBACK;

  const response = json(payload, payload.source === "fallback" ? 60 : 600);
  try { context.waitUntil(cache.put(cacheKey, response.clone())); } catch (_) {}
  return response;
}
