/* 1. Canonical host: www.ezbooknative.site -> ezbooknative.site (301).
      The apex serves the site directly; www redirects to it.
   2. Live release info in the HTML itself. The static pages carry no version
      number; HTMLRewriter fills it in on every page view from the same cached
      GitHub lookup that backs /api/latest-release, so curl, link previews and
      readers without JavaScript see the real version too. If GitHub cannot be
      reached the page is served untouched (generic "see Releases" text). */
import { getLatestRelease } from "./lib/release.js";

export async function onRequest(context) {
  const url = new URL(context.request.url);
  if (url.hostname === "www.ezbooknative.site") {
    url.hostname = "ezbooknative.site";
    return Response.redirect(url.toString(), 301);
  }

  const response = await context.next();
  const type = response.headers.get("content-type") || "";
  if (context.request.method !== "GET" || !response.ok || !type.includes("text/html")) {
    return response;
  }

  let rel = null;
  try { rel = await getLatestRelease(context); } catch (_) {}
  if (!rel || !rel.version) return response;

  const version = String(rel.version);
  let dateLabel = "";
  if (rel.published_at) {
    const d = new Date(rel.published_at);
    if (!isNaN(d.getTime())) {
      dateLabel = d.toLocaleDateString("en-US", { year: "numeric", month: "short", day: "numeric", timeZone: "UTC" });
    }
  }
  const apk = (rel.assets || []).find((a) => /\.apk$/i.test(a.name || "")) || null;

  return new HTMLRewriter()
    .on("[data-release-version]", { element(el) { el.setInnerContent(`v${version}`); } })
    .on("[data-release-published]", { element(el) { el.setInnerContent(dateLabel ? ` · ${dateLabel}` : ""); } })
    .on("[data-release-link]", {
      element(el) { if (rel.html_url) el.setAttribute("href", rel.html_url); },
    })
    .on("[data-release-apk]", {
      element(el) {
        if (apk && apk.browser_download_url) {
          el.setAttribute("href", apk.browser_download_url);
          el.setAttribute("download", "");
        } else if (rel.html_url) {
          el.setAttribute("href", rel.html_url);
          el.removeAttribute("download");
        }
      },
    })
    .on("[data-release-apk-label]", {
      element(el) { el.setInnerContent(apk ? `Download v${version} APK` : "GitHub Releases"); },
    })
    .on("[data-release-root]", {
      element(el) { el.setAttribute("class", `${el.getAttribute("class") || ""} is-live`.trim()); },
    })
    .transform(response);
}
