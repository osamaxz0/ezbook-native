/* Canonical host: www.ezbooknative.site -> ezbooknative.site (301).
   The apex serves the site directly; www redirects to it. */
export async function onRequest(context) {
  const url = new URL(context.request.url);
  if (url.hostname === "www.ezbooknative.site") {
    url.hostname = "ezbooknative.site";
    return Response.redirect(url.toString(), 301);
  }
  return context.next();
}
