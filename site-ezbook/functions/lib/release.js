/* Shared latest-release lookup for the Pages Functions (no route of its own:
 * it exports no onRequest handler).
 *
 * Asks GitHub's unauthenticated API for the latest release of
 * osamaxz0/ezbook-native (optional GITHUB_TOKEN secret raises the rate limit),
 * falls back to the releases Atom feed when the API is rate limited, and
 * finally to a version-free stub. The stub deliberately carries no version
 * number, so no number can go stale in this repo. Results are cached at the
 * edge; nothing here throws.
 */
export const REPO = "osamaxz0/ezbook-native";

export const FALLBACK = {
  version: null,
  tag: null,
  name: "ezBookkeeping Native",
  html_url: `https://github.com/${REPO}/releases`,
  published_at: null,
  assets: [],
  source: "fallback",
};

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

/* Edge-cached lookup shared by /api/latest-release and the HTML rewriter, so a
   page view and the API call reuse one GitHub request. */
export async function getLatestRelease(context) {
  const { request, env } = context;
  const cache = caches.default;
  const cacheKey = new Request(new URL("/__latest-release-cache", request.url).toString(), { method: "GET" });
  try {
    const hit = await cache.match(cacheKey);
    if (hit) return await hit.json();
  } catch (_) {}

  let payload = null;
  try { payload = await fromApi(env && env.GITHUB_TOKEN); } catch (_) {}
  if (!payload) {
    try { payload = await fromAtom(); } catch (_) {}
  }
  if (!payload) payload = FALLBACK;

  const ttl = payload.source === "fallback" ? 60 : 600;
  try {
    const stored = new Response(JSON.stringify(payload), {
      headers: { "content-type": "application/json", "cache-control": `public, s-maxage=${ttl}` },
    });
    context.waitUntil(cache.put(cacheKey, stored));
  } catch (_) {}
  return payload;
}
