/* Pages Function: GET /api/latest-release
 *
 * Returns the latest GitHub Release for osamaxz0/ezbook-native as JSON so the
 * static site can show the real version / download link without calling GitHub
 * from the browser. The lookup, caching and version-free fallback live in
 * ../lib/release.js. Never throws a 500.
 */
import { getLatestRelease } from "../lib/release.js";

export async function onRequestGet(context) {
  const payload = await getLatestRelease(context);
  const cacheSeconds = payload.source === "fallback" ? 60 : 600;
  return new Response(JSON.stringify(payload), {
    status: 200,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": `public, max-age=60, s-maxage=${cacheSeconds}`,
      "access-control-allow-origin": "*",
    },
  });
}
